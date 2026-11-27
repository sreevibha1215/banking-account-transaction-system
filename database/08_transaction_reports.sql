-- Report 1: Account balance overview

SELECT
    account_id,
    account_number,
    account_type,
    ownership_type,
    status,
    balance
FROM accounts
ORDER BY account_id;
-- Report 2: Account-wise transaction summary

SELECT
    a.account_id,
    a.account_number,

    COUNT(t.transaction_id) AS transaction_count,

    COALESCE(SUM(
        CASE
            WHEN t.transaction_type = 'CREDIT'
            THEN t.amount
            ELSE 0
        END
    ), 0) AS total_credits,

    COALESCE(SUM(
        CASE
            WHEN t.transaction_type = 'DEBIT'
            THEN t.amount
            ELSE 0
        END
    ), 0) AS total_debits,

    COALESCE(SUM(
        CASE
            WHEN t.transaction_type = 'CREDIT'
            THEN t.amount
            WHEN t.transaction_type = 'DEBIT'
            THEN -t.amount
            ELSE 0
        END
    ), 0) AS net_amount

FROM accounts a

LEFT JOIN transactions t
    ON a.account_id = t.account_id

GROUP BY
    a.account_id,
    a.account_number

ORDER BY a.account_id;
-- Report 3: Transaction statement with running balance

SELECT
    t.account_id,
    t.transaction_id,
    b.operation_type,
    t.transaction_type,
    t.amount,

    ROW_NUMBER() OVER (
        PARTITION BY t.account_id
        ORDER BY t.transaction_id
    ) AS transaction_sequence,

    SUM(
        CASE
            WHEN t.transaction_type = 'CREDIT'
            THEN t.amount
            ELSE -t.amount
        END
    ) OVER (
        PARTITION BY t.account_id
        ORDER BY t.transaction_id
        ROWS BETWEEN UNBOUNDED PRECEDING
        AND CURRENT ROW
    ) AS calculated_running_balance,

    t.balance_after AS recorded_balance,
    t.created_at

FROM transactions t

JOIN banking_operations b
    ON t.operation_id = b.operation_id

ORDER BY
    t.account_id,
    t.transaction_id;