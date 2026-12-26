Migrazioni specifiche di H2 (database dei test). I trigger di immutabilità
di PostgreSQL (V3, V8) non hanno un equivalente SQL in H2: nei test l'immutabilità
è verificata a livello applicativo (@Immutable, hash SHA-256).
