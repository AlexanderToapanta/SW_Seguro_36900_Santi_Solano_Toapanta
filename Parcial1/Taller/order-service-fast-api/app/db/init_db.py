"""Crea las tablas de order_db y las reglas de inmutabilidad.

Los triggers se aplican a nivel de base de datos, por lo que se cumplen
incluso si alguien ejecuta SQL directamente o logra una inyección:

- order_status_history: no admite UPDATE ni DELETE (evidencia de auditoría).
- order_items: no admite UPDATE ni DELETE (lo comprado no cambia).
- orders: no admite DELETE (los pedidos se cancelan, no se borran).

Todas las sentencias son texto fijo; no reciben datos de usuarios.
"""

from sqlalchemy import text

from app.db.session import Base, engine
from app.models import order  # noqa: F401  (registra los modelos)

_PROTECTION_SQL = [
    """
    CREATE OR REPLACE FUNCTION secureshop_block_change() RETURNS trigger AS $$
    BEGIN
        RAISE EXCEPTION 'Operación % no permitida sobre %', TG_OP, TG_TABLE_NAME
            USING ERRCODE = 'insufficient_privilege';
    END;
    $$ LANGUAGE plpgsql
    """,
    "DROP TRIGGER IF EXISTS trg_history_inmutable ON order_status_history",
    """
    CREATE TRIGGER trg_history_inmutable
    BEFORE UPDATE OR DELETE ON order_status_history
    FOR EACH ROW EXECUTE FUNCTION secureshop_block_change()
    """,
    "DROP TRIGGER IF EXISTS trg_items_inmutable ON order_items",
    """
    CREATE TRIGGER trg_items_inmutable
    BEFORE UPDATE OR DELETE ON order_items
    FOR EACH ROW EXECUTE FUNCTION secureshop_block_change()
    """,
    "DROP TRIGGER IF EXISTS trg_orders_sin_borrado ON orders",
    """
    CREATE TRIGGER trg_orders_sin_borrado
    BEFORE DELETE ON orders
    FOR EACH ROW EXECUTE FUNCTION secureshop_block_change()
    """,
]


def init_db() -> None:
    Base.metadata.create_all(bind=engine)
    with engine.begin() as connection:
        for statement in _PROTECTION_SQL:
            connection.execute(text(statement))


if __name__ == "__main__":
    init_db()
