CREATE TABLE admin_invariant_lock (
    id BIGINT PRIMARY KEY,

    CONSTRAINT chk_admin_invariant_lock_singleton
        CHECK (id = 1)
);

INSERT INTO admin_invariant_lock (id)
VALUES (1);