"""Comprueba los SQL reales de GameDatabase con SQLite, sin sustituir la prueba en Android."""
from pathlib import Path
import re
import sqlite3
import unittest

SOURCE = (Path(__file__).resolve().parents[1] / 'app/src/main/java/com/example/tragaperras/data/GameDatabase.java').read_text()


def statements(method):
    """Extrae las sentencias constantes de un método del ayudante de la base de datos."""
    body = SOURCE.split(f'void {method}(', 1)[1].split('\n    }', 1)[0]
    return [''.join(re.findall(r'"([^"\\]*(?:\\.[^"\\]*)*)"', part))
            for part in re.findall(r'db\.execSQL\((.*?)\);', body, re.S)]


def database(version):
    """Prepara una base de la versión indicada con una jugada local y saldo conocido."""
    db = sqlite3.connect(':memory:')
    db.execute('PRAGMA foreign_keys=ON')
    for sql in statements('onCreate'): db.execute(sql)
    if version >= 2:
        for sql in statements('addDeviceColumns'): db.execute(sql)
    if version >= 3:
        for sql in statements('addCommunityColumns'): db.execute(sql)
    db.execute('INSERT INTO sessions(id, started_at, initial_coins) VALUES (1, 1000, 100)')
    db.execute('UPDATE player SET coins=190, session_id=1 WHERE id=1')
    db.execute('INSERT INTO spins(session_id,played_at,s0,s1,s2,cost,prize,balance_before,balance_after) VALUES(1,1000,2,2,2,10,100,100,190)')
    return db


class MigrationTest(unittest.TestCase):
    """Las comprobaciones protegen los datos previos y la identidad de recibos online."""

    def test_from_product_one(self):
        """La actualización 1 a 3 conserva el saldo y el giro antiguo."""
        with database(1) as db:
            for method in ['addDeviceColumns', 'addCommunityColumns']:
                for sql in statements(method): db.execute(sql)
            self.assertEqual(db.execute('SELECT coins FROM player').fetchone()[0], 190)
            self.assertEqual(db.execute('SELECT prize, community_uid, community_bonus FROM spins').fetchone(), (100, None, 0))

    def test_from_product_two(self):
        """La actualización 2 a 3 mantiene también ubicación y duración."""
        with database(2) as db:
            db.execute('UPDATE spins SET duration_ms=2200, latitude=40.4, longitude=-3.7')
            for sql in statements('addCommunityColumns'): db.execute(sql)
            self.assertEqual(db.execute('SELECT duration_ms,latitude,longitude FROM spins').fetchone(), (2200, 40.4, -3.7))

    def test_local_spins_can_repeat_null_identity(self):
        """El índice de recibos no impide añadir nuevas jugadas locales."""
        with database(3) as db:
            db.execute('INSERT INTO spins(session_id,played_at,s0,s1,s2,cost,prize,balance_before,balance_after) VALUES(1,2000,0,1,2,10,0,190,180)')
            self.assertEqual(db.execute('SELECT COUNT(*) FROM spins').fetchone()[0], 2)

    def test_remote_receipt_cannot_duplicate(self):
        """Dos importaciones del mismo UID e identificador no pueden duplicar la fila."""
        with database(3) as db:
            db.execute("UPDATE spins SET community_uid='alice', community_operation='receipt'")
            with self.assertRaises(sqlite3.IntegrityError):
                db.execute("INSERT INTO spins(session_id,played_at,s0,s1,s2,cost,prize,balance_before,balance_after,community_uid,community_operation) VALUES(1,2000,0,1,2,10,0,100,90,'alice','receipt')")

    def test_remote_sessions_do_not_replace_local_wallet(self):
        """Crear una sesión comunitaria no toca el registro del jugador local."""
        with database(3) as db:
            db.execute('INSERT INTO sessions(id,started_at,initial_coins) VALUES(2,2000,100)')
            db.execute("INSERT INTO community_sessions VALUES('alice',1,2)")
            self.assertEqual(db.execute('SELECT coins,session_id FROM player').fetchone(), (190, 1))
            self.assertEqual(db.execute('PRAGMA foreign_key_check').fetchall(), [])


if __name__ == '__main__':
    unittest.main(verbosity=2)
