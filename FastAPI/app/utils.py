from fastapi import HTTPException, status
from sqlalchemy.orm import Session
from sqlalchemy.exc import IntegrityError

def safe_delete_entity(db: Session, entity, conflict_detail: str):
    """
    Tente de supprimer une entité et gère les erreurs d'intégrité (Foreign Key).
    """
    try:
        db.delete(entity)
        db.commit()
    except Exception as e:
        db.rollback()
        # Check if it's an integrity error
        if "foreign key constraint" in str(e).lower() or isinstance(e, IntegrityError) or "integrityerror" in str(type(e)).lower():
             raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail=conflict_detail
            )
        raise e
