BEGIN;

ALTER TABLE public.banking_operations
DROP CONSTRAINT banking_operations_operation_type_check;

ALTER TABLE public.banking_operations
ADD CONSTRAINT banking_operations_operation_type_check
CHECK (
    operation_type IN (
        'DEPOSIT',
        'WITHDRAWAL',
        'TRANSFER',
        'INTEREST'
    )
);

COMMIT;