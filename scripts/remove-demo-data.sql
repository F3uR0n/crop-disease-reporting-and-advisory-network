-- Removes every demo record created by DemoDataSeeder. Real users and their data are not touched.
-- 1. First set DEMO_DATA_ENABLED=false (otherwise the seeder recreates the data on the next start).
-- 2. Run this in the Railway MySQL "Data" tab, MySQL Workbench, or the mysql client.
-- 3. Optionally delete the photo folder <upload dir>/cases/demo/ on the volume.
-- Demo users are recognised by the reserved phone range 019000000xx.
-- Seasonal forecasts are not removed (they are not linked to demo users).

DELETE FROM notifications
WHERE user_id IN (SELECT id FROM users WHERE phone LIKE '019000000__');

DELETE FROM case_symptoms
WHERE case_id IN (SELECT dc.id FROM disease_cases dc JOIN users u ON u.id = dc.farmer_id
                  WHERE u.phone LIKE '019000000__');

DELETE FROM case_images
WHERE case_id IN (SELECT dc.id FROM disease_cases dc JOIN users u ON u.id = dc.farmer_id
                  WHERE u.phone LIKE '019000000__');

DELETE FROM case_status_history
WHERE case_id IN (SELECT dc.id FROM disease_cases dc JOIN users u ON u.id = dc.farmer_id
                  WHERE u.phone LIKE '019000000__');

DELETE FROM disease_cases
WHERE farmer_id IN (SELECT id FROM users WHERE phone LIKE '019000000__');

-- Chatbot conversations (Feature 21); chat_messages are removed by ON DELETE CASCADE.
DELETE FROM chat_sessions
WHERE user_id IN (SELECT id FROM users WHERE phone LIKE '019000000__');

DELETE FROM farmers        WHERE id IN (SELECT id FROM users WHERE phone LIKE '019000000__');
DELETE FROM experts        WHERE id IN (SELECT id FROM users WHERE phone LIKE '019000000__');
DELETE FROM field_officers WHERE id IN (SELECT id FROM users WHERE phone LIKE '019000000__');
DELETE FROM admins         WHERE id IN (SELECT id FROM users WHERE phone LIKE '019000000__');

DELETE FROM users WHERE phone LIKE '019000000__';
