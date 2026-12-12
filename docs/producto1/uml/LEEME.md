# Diagramas de clases

`UML_datos.svg` y `UML_interfaz.svg` separan el diagrama en dos vistas legibles. Se muestran atributos y operaciones principales; se omiten constructores, accesores y parte de los métodos heredados. La fuente completa de relaciones está en `Diagrama_clases.mmd`.

Las flechas con triángulo vacío representan herencia. Si la línea es discontinua, representa la implementación de una interfaz. Las flechas simples indican que una clase conoce o utiliza otra. Una dependencia discontinua indica uso puntual.

Las interfaces HomeView, GameView e HistoryView del archivo Mermaid son alias de HomePresenter.View, GamePresenter.View e HistoryPresenter.View. No son archivos Java adicionales.

GameActivity contiene tres ReelView. ReelView y SpinAdapter utilizan SymbolArt; MainActivity usa el formateo de SpinAdapter y HistoryActivity lo utiliza para su lista. Estas dependencias auxiliares figuran en Mermaid y se explican junto a la vista de interfaz de la memoria.

La separación permite cambiar dibujos sin alterar premios, probar reglas sin Android y sustituir el repositorio sin cambiar el contrato de los presentadores. GameDatabase extiende SQLiteOpenHelper; ReelView extiende View; SpinAdapter extiende BaseAdapter.
