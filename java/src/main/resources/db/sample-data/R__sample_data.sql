-- Demo data, loaded only with the "local" profile (see application-local.yml).
INSERT INTO time_deposits (id, plan_type, days, balance)
VALUES (1, 'basic', 45, 10000.00),
       (2, 'student', 200, 10000.00),
       (3, 'student', 400, 10000.00),
       (4, 'premium', 30, 10000.00),
       (5, 'premium', 90, 10000.00)
ON CONFLICT (id) DO NOTHING;

INSERT INTO withdrawals (id, time_deposit_id, amount, date)
VALUES (1, 1, 250.00, '2026-10-01'),
       (2, 1, 100.00, '2026-11-01'),
       (3, 5, 500.00, '2026-11-15')
ON CONFLICT (id) DO NOTHING;
