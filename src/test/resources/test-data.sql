-- Test Data for Integration Tests
-- This file provides sample data for database integration testing

-- Insert sample customers (if customer table exists)
-- INSERT INTO customers (id, name, credit_limit) VALUES 
-- ('CUST001', 'Acme Corporation', 50000.00),
-- ('CUST002', 'Tech Solutions Inc', 75000.00),
-- ('CUST003', 'Global Enterprises', 100000.00);

-- Insert sample sales orders for testing
-- Note: These are for reference only - actual test data should be created in tests

-- Sample order 1 - Draft status
-- INSERT INTO sales_orders (
--     id, order_number, customer_id, customer_name, total_amount, currency, 
--     status, credit_limit, notes, created_at, updated_at, version
-- ) VALUES (
--     UUID(), 'SO-TEST-001', 'CUST001', 'Acme Corporation', 15000.00, 'USD',
--     'DRAFT', 50000.00, 'Test draft order', NOW(), NOW(), 1
-- );

-- Sample order 2 - Submitted status
-- INSERT INTO sales_orders (
--     id, order_number, customer_id, customer_name, total_amount, currency, 
--     status, credit_limit, notes, created_at, updated_at, version
-- ) VALUES (
--     UUID(), 'SO-TEST-002', 'CUST002', 'Tech Solutions Inc', 45000.00, 'USD',
--     'SUBMITTED', 75000.00, 'Test submitted order', NOW(), NOW(), 1
-- );

-- Sample order 3 - Approved status
-- INSERT INTO sales_orders (
--     id, order_number, customer_id, customer_name, total_amount, currency, 
--     status, credit_limit, approved_by, approval_date, notes, created_at, updated_at, version
-- ) VALUES (
--     UUID(), 'SO-TEST-003', 'CUST003', 'Global Enterprises', 25000.00, 'EUR',
--     'APPROVED', 100000.00, 'test.user', NOW(), 'Test approved order', NOW(), NOW(), 2
-- );

-- Sample order 4 - Rejected status
-- INSERT INTO sales_orders (
--     id, order_number, customer_id, customer_name, total_amount, currency, 
--     status, credit_limit, notes, created_at, updated_at, version
-- ) VALUES (
--     UUID(), 'SO-TEST-004', 'CUST001', 'Acme Corporation', 80000.00, 'USD',
--     'REJECTED', 50000.00, 'Credit limit exceeded', NOW(), NOW(), 1
-- );

-- Sample order 5 - Completed status
-- INSERT INTO sales_orders (
--     id, order_number, customer_id, customer_name, total_amount, currency, 
--     status, credit_limit, approved_by, approval_date, notes, created_at, updated_at, version
-- ) VALUES (
--     UUID(), 'SO-TEST-005', 'CUST002', 'Tech Solutions Inc', 35000.00, 'USD',
--     'COMPLETED', 75000.00, 'test.user', NOW(), 'Test completed order', NOW(), NOW(), 3
-- );
