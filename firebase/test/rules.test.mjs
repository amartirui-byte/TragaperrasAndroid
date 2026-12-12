import { before, after, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { randomUUID } from 'node:crypto';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, getDocs, updateDoc, deleteDoc, collection, query, orderBy, limit, runTransaction, serverTimestamp } from 'firebase/firestore';

const projectId = 'demo-tragaperras';
let env, alice, bob;

// Los tokens de estos contextos son de prueba y solo se aceptan en el emulador local.
function member(uid) { return env.authenticatedContext(uid, { firebase: { sign_in_provider: 'google.com' } }).firestore(); }
// Prepara un jugador nuevo con el mismo saldo y récord que asigna Android.
function profile(name) {
  return { name, coins: 100, bestCoins: 100, session: 1, totalSpins: 0, lastOperationId: '', lastSpinId: '', updatedAt: serverTimestamp() };
}
// El bote de partida se comparte entre las cuentas simuladas de cada prueba.
function initialPot() {
  return { coins: 100, awards: 0, lastAward: 0, lastWinnerUid: '', lastWinnerName: '', lastUid: '', lastOperationId: '', updatedAt: serverTimestamp() };
}

// Reproduce el protocolo de la app para comprobar las reglas con escrituras reales.
async function operation(db, uid, id, symbols = [0, 1, 2], kind = 'spin', alter = () => {}, retries = 2) {
  let observedPlayer, observedPot;
  return runTransaction(db, async tx => {
    const receiptRef = doc(db, `players/${uid}/operations/${id}`);
    const existing = await tx.get(receiptRef);
    if (existing.exists()) return existing.data();
    const playerRef = doc(db, `players/${uid}`), potRef = doc(db, 'shared/pot');
    const p = (await tx.get(playerRef)).data(), pot = (await tx.get(potRef)).data();
    observedPlayer = p.lastOperationId; observedPot = pot.lastOperationId;
    const [s0, s1, s2] = kind === 'spin' ? symbols : [0, 0, 0];
    const triple = s0 === s1 && s1 === s2, pair = s0 === s1 || s0 === s2 || s1 === s2;
    const basePrize = kind === 'spin' ? (triple ? 100 : pair ? 10 : 0) : 0;
    const bonus = kind === 'spin' && triple && s0 === 4 ? pot.coins + 1 : 0;
    const r = { kind, session: p.session + (kind === 'reset' ? 1 : 0), before: p.coins,
      after: kind === 'reset' ? 100 : p.coins - 10 + basePrize + bonus, basePrize, bonus,
      cost: kind === 'spin' ? 10 : 0, potBefore: kind === 'spin' ? pot.coins : 0,
      potAfter: kind === 'spin' ? (bonus ? 0 : pot.coins + 1) : 0, s0, s1, s2, playedAt: serverTimestamp() };
    const next = { ...p, coins: r.after, bestCoins: Math.max(p.bestCoins, r.after), session: r.session,
      totalSpins: p.totalSpins + (kind === 'spin' ? 1 : 0), lastOperationId: id,
      lastSpinId: kind === 'spin' ? id : '', updatedAt: serverTimestamp() };
    const nextPot = { ...pot, coins: r.potAfter, lastOperationId: id, lastUid: uid, updatedAt: serverTimestamp() };
    if (bonus) Object.assign(nextPot, { awards: pot.awards + 1, lastAward: bonus, lastWinnerUid: uid, lastWinnerName: p.name });
    const writes = { r, next, nextPot, omitPot: false, omitProfile: false };
    alter(writes);
    tx.set(receiptRef, writes.r);
    if (!writes.omitProfile) tx.set(playerRef, writes.next);
    if (kind === 'spin' && !writes.omitPot) tx.set(potRef, writes.nextPot);
    return writes.r;
  }).catch(async error => {
    // Igual que Android: conserva el ID y solo reintenta si se acredita una escritura concurrente.
    if (error.code !== 'permission-denied' || retries === 0 || observedPlayer === undefined) throw error;
    const p = (await getDoc(doc(db, `players/${uid}`))).data(), pot = (await getDoc(doc(db, 'shared/pot'))).data();
    if (p.lastOperationId === observedPlayer && pot.lastOperationId === observedPot) throw error;
    return operation(db, uid, id, symbols, kind, alter, retries - 1);
  });
}

before(async () => {
  env = await initializeTestEnvironment({ projectId, firestore: { rules: await readFile('firestore.rules', 'utf8') } });
});
beforeEach(async () => {
  await env.clearFirestore(); alice = member('alice'); bob = member('bob');
  await setDoc(doc(alice, 'players/alice'), profile('Alicia'));
  await setDoc(doc(bob, 'players/bob'), profile('Roberto'));
  await setDoc(doc(alice, 'shared/pot'), initialPot());
});
after(async () => { if (env) await env.cleanup(); });

test('Google puede crear su perfil, leer el bote y cambiar su alias', async () => {
  await assertSucceeds(updateDoc(doc(alice, 'players/alice'), { name: 'Ali', updatedAt: serverTimestamp() }));
  assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().coins, 100);
});
test('sin sesión y con proveedor anónimo no hay acceso', async () => {
  await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), 'shared/pot')));
  const anonymous = env.authenticatedContext('anon', { firebase: { sign_in_provider: 'anonymous' } }).firestore();
  await assertFails(setDoc(doc(anonymous, 'players/anon'), profile('Anon')));
});
test('no se puede crear otra cuenta ni concederse un saldo inicial mayor', async () => {
  await assertFails(setDoc(doc(alice, 'players/charlie'), profile('Carlos')));
  const charlie = member('charlie');
  await assertFails(setDoc(doc(charlie, 'players/charlie'), { ...profile('Carlos'), coins: 1000, bestCoins: 1000 }));
});
test('no se aceptan campos privados añadidos ni alias vacíos', async () => {
  await assertFails(updateDoc(doc(alice, 'players/alice'), { email: 'no-publicar@example.test', updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(alice, 'players/alice'), { name: '', updatedAt: serverTimestamp() }));
});
test('un giro sin premio descuenta diez y aporta una moneda', async () => {
  const id = randomUUID(); await assertSucceeds(operation(alice, 'alice', id));
  assert.equal((await getDoc(doc(alice, 'players/alice'))).data().coins, 90);
  assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().coins, 101);
});
test('la pareja conserva el saldo y un trío normal paga cien', async () => {
  await operation(alice, 'alice', randomUUID(), [0, 1, 0]);
  assert.equal((await getDoc(doc(alice, 'players/alice'))).data().coins, 100);
  await operation(alice, 'alice', randomUUID(), [2, 2, 2]);
  assert.equal((await getDoc(doc(alice, 'players/alice'))).data().coins, 190);
});
test('tres gemas pagan el bote más la aportación y conservan el ganador', async () => {
  await operation(alice, 'alice', randomUUID(), [4, 4, 4]);
  const p = (await getDoc(doc(alice, 'players/alice'))).data(), pot = (await getDoc(doc(alice, 'shared/pot'))).data();
  assert.equal(p.coins, 291); assert.equal(p.bestCoins, 291); assert.equal(pot.coins, 0);
  assert.equal(pot.lastAward, 101); assert.equal(pot.lastWinnerUid, 'alice');
});
test('saldo, recibo y bote deben escribirse juntos', async () => {
  await assertFails(operation(alice, 'alice', randomUUID(), [0, 1, 2], 'spin', w => { w.omitPot = true; }));
  await assertFails(operation(alice, 'alice', randomUUID(), [0, 1, 2], 'spin', w => { w.omitProfile = true; }));
  assert.equal((await getDoc(doc(alice, 'players/alice'))).data().coins, 100);
});
test('no se puede inventar un premio ni un símbolo', async () => {
  await assertFails(operation(alice, 'alice', randomUUID(), [0, 1, 2], 'spin', w => { w.r.basePrize = 500; w.r.after = 590; w.next.coins = 590; w.next.bestCoins = 590; }));
  await assertFails(operation(alice, 'alice', randomUUID(), [8, 8, 8]));
});
test('no se permite modificar directamente monedas ni bote', async () => {
  await assertFails(updateDoc(doc(alice, 'players/alice'), { coins: 200, bestCoins: 200, updatedAt: serverTimestamp() }));
  await assertFails(updateDoc(doc(alice, 'shared/pot'), { coins: 9999, updatedAt: serverTimestamp() }));
});
test('no se puede omitir la aportación al bote ni pagar un bote falso', async () => {
  await assertFails(operation(alice, 'alice', randomUUID(), [0, 1, 2], 'spin', w => { w.nextPot.coins = 100; w.r.potAfter = 100; }));
  await assertFails(operation(alice, 'alice', randomUUID(), [4, 4, 4], 'spin', w => { w.r.bonus = 500; }));
});
test('recibo privado e inmutable: otra cuenta no puede leerlo ni cambiarlo', async () => {
  const id = randomUUID(); await operation(alice, 'alice', id);
  await assertFails(getDoc(doc(bob, `players/alice/operations/${id}`)));
  await assertFails(updateDoc(doc(alice, `players/alice/operations/${id}`), { after: 999 }));
  await assertFails(operation(bob, 'alice', randomUUID()));
});
test('no se permite borrar perfiles, bote ni recibos', async () => {
  const id = randomUUID(); await operation(alice, 'alice', id);
  for (const path of ['players/alice', 'shared/pot', `players/alice/operations/${id}`]) await assertFails(deleteDoc(doc(alice, path)));
});
test('repetir el mismo identificador desde otra conexión cobra una sola vez', async () => {
  const id = randomUUID(); await operation(alice, 'alice', id);
  await operation(member('alice'), 'alice', id);
  assert.equal((await getDoc(doc(alice, 'players/alice'))).data().totalSpins, 1);
  assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().coins, 101);
});
test('un recibo antiguo sigue siendo idempotente después de más jugadas', async () => {
  const old = randomUUID(); await operation(alice, 'alice', old);
  await operation(alice, 'alice', randomUUID()); await operation(alice, 'alice', old);
  assert.equal((await getDoc(doc(alice, 'players/alice'))).data().totalSpins, 2);
});
test('dos jugadores concurrentes no pierden aportaciones', async () => {
  await Promise.all([operation(alice, 'alice', randomUUID()), operation(bob, 'bob', randomUUID())]);
  assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().coins, 102);
});
test('dos premios concurrentes no pagan dos veces el mismo bote', async () => {
  await Promise.all([operation(alice, 'alice', randomUUID(), [4, 4, 4]), operation(bob, 'bob', randomUUID(), [4, 4, 4])]);
  const a = (await getDoc(doc(alice, 'players/alice'))).data().coins, b = (await getDoc(doc(bob, 'players/bob'))).data().coins;
  assert.equal(a + b, 482); assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().awards, 2);
});
test('nueva partida conserva el récord sin alterar el bote', async () => {
  await operation(alice, 'alice', randomUUID(), [4, 4, 4]);
  await operation(alice, 'alice', randomUUID(), undefined, 'reset');
  const p = (await getDoc(doc(alice, 'players/alice'))).data();
  assert.equal(p.coins, 100); assert.equal(p.bestCoins, 291); assert.equal(p.session, 2); assert.equal(p.totalSpins, 1);
  assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().coins, 0);
});
test('saldo insuficiente no crea un giro ni cambia el bote', async () => {
  await env.withSecurityRulesDisabled(ctx => updateDoc(doc(ctx.firestore(), 'players/alice'), { coins: 0 }));
  await assertFails(operation(alice, 'alice', randomUUID()));
  assert.equal((await getDoc(doc(alice, 'shared/pot'))).data().coins, 100);
});
test('el ranking ordena y limita diez perfiles; una consulta sin límite se rechaza', async () => {
  await env.withSecurityRulesDisabled(async ctx => {
    for (let i = 0; i < 12; i++) await setDoc(doc(ctx.firestore(), `players/player${i}`), { ...profile(`Jugador${i}`), bestCoins: 200 + i });
  });
  const result = await getDocs(query(collection(alice, 'players'), orderBy('bestCoins', 'desc'), limit(10)));
  assert.equal(result.size, 10); assert.equal(result.docs[0].data().bestCoins, 211);
  await assertFails(getDocs(collection(alice, 'players')));
});
test('la consulta REST de Firebase devuelve enteros como texto y aplica el top diez', async () => {
  // JWT sin firma exclusivamente para el emulador: nunca se usa en la app Android.
  const payload = { sub: 'alice', user_id: 'alice', aud: projectId, iss: `https://securetoken.google.com/${projectId}`,
    iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 3600,
    firebase: { sign_in_provider: 'google.com', identities: {} } };
  const token = Buffer.from(JSON.stringify({ alg: 'none', typ: 'JWT' })).toString('base64url') + '.' + Buffer.from(JSON.stringify(payload)).toString('base64url') + '.';
  const response = await fetch(`http://${process.env.FIRESTORE_EMULATOR_HOST}/v1/projects/${projectId}/databases/(default)/documents:runQuery`, {
    method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ structuredQuery: { from: [{ collectionId: 'players' }], orderBy: [{ field: { fieldPath: 'bestCoins' }, direction: 'DESCENDING' }], limit: 10 } })
  });
  assert.equal(response.status, 200); const rows = await response.json();
  assert.equal(rows.filter(row => row.document).length, 2); assert.equal(rows[0].document.fields.bestCoins.integerValue, '100');
});
