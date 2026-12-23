-- New accounts store the email in lowercase. Existing ones are converted only when no other
-- account uses the same address in a different letter case. Conflicting accounts are left
-- exactly as they are: see "E-mails com maiúsculas" in docs/deployment.md.
UPDATE users u
SET email = LOWER(u.email)
WHERE u.email <> LOWER(u.email)
  AND NOT EXISTS (
      SELECT 1 FROM users other
      WHERE other.id <> u.id AND LOWER(other.email) = LOWER(u.email)
  );

-- Supports the lookup made on registration. Not unique, because conflicts may still exist.
CREATE INDEX users_email_lower ON users (LOWER(email));

DO $$
DECLARE
    conflicts INTEGER;
BEGIN
    SELECT COUNT(*) INTO conflicts
    FROM (SELECT 1 FROM users GROUP BY LOWER(email) HAVING COUNT(*) > 1) repeated;
    IF conflicts > 0 THEN
        RAISE WARNING '% email(s) belong to more than one account and were not changed', conflicts;
    END IF;
END $$;
