# RIKKEI DIGITAL BANK - ENTITY RELATIONSHIP DIAGRAM (ERD)

Dưới đây là thiết kế ERD của hệ thống được mô hình hóa bằng cú pháp **Mermaid**.

```mermaid
erDiagram
    users {
        uuid id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        timestamp_tz created_at
        timestamp_tz updated_at
    }

    roles {
        bigint id PK
        varchar name UK
    }

    user_roles {
        uuid user_id PK, FK
        bigint role_id PK, FK
    }

    customers {
        uuid id PK
        uuid user_id FK, UK
        varchar phone_number UK
        varchar customer_type
        varchar status
        timestamp_tz created_at
        timestamp_tz updated_at
    }

    individual_customers {
        uuid customer_id PK, FK
        varchar identity_number UK "Encrypted"
        varchar full_name
        date birth_date
        varchar gender
    }

    business_customers {
        uuid customer_id PK, FK
        varchar tax_code UK
        varchar registration_number UK
        varchar company_name
        varchar representative_name
    }

    kyc_profiles {
        uuid id PK
        uuid customer_id FK
        varchar kyc_status
        varchar document_type
        varchar document_front_url
        varchar document_back_url
        varchar face_video_url
        timestamp_tz created_at
    }

    bank_accounts {
        uuid id PK
        uuid customer_id FK
        varchar account_number UK
        decimal balance
        decimal available_balance
        varchar status
        varchar currency
        integer version
        timestamp_tz created_at
        timestamp_tz updated_at
    }

    beneficiaries {
        bigint id PK
        uuid customer_id FK
        varchar beneficiary_account_number
        varchar nick_name
        timestamp_tz deleted_at
    }

    transfers {
        uuid id PK
        uuid customer_id FK
        uuid source_account_id FK
        decimal amount
        decimal fee
        varchar transfer_type
        varchar status
        varchar otp_hash
        timestamp_tz otp_expired_at
        timestamp_tz created_at
    }

    transactions {
        bigint id PK
        uuid account_id FK
        uuid transfer_id FK
        decimal amount
        decimal post_balance
        varchar description
        timestamp_tz created_at
    }

    transfer_limits {
        bigint id PK
        varchar kyc_status UK
        decimal max_amount_per_day
        decimal max_amount_per_transaction
    }

    transfer_fee_rules {
        bigint id PK
        varchar transfer_type
        decimal flat_fee
        decimal percentage_fee
        decimal min_fee
        decimal max_fee
        timestamp_tz effective_from
        timestamp_tz effective_to
    }

    balance_snapshots {
        bigint id PK
        uuid account_id FK
        decimal balance
        date snapshot_date
    }

    saving_products {
        bigint id PK
        integer term_months
        decimal interest_rate
        decimal early_withdrawal_rate
        timestamp_tz deleted_at
    }

    saving_deposits {
        uuid id PK
        uuid customer_id FK
        uuid source_account_id FK
        bigint product_id FK
        decimal deposit_amount
        decimal accumulated_interest
        varchar status
        timestamp_tz start_date
        timestamp_tz maturity_date
        timestamp_tz closed_at
    }

    devices {
        bigint id PK
        uuid user_id FK
        varchar device_fingerprint UK
        varchar device_name
        varchar os_version
        timestamp_tz created_at
        timestamp_tz last_used_at
    }

    login_histories {
        bigint id PK
        uuid user_id FK
        bigint device_id FK
        varchar ip_address
        varchar location_city
        varchar status
        varchar failure_reason
        timestamp_tz created_at
    }

    fraud_rules {
        bigint id PK
        varchar rule_code UK
        decimal threshold_value
        varchar description
        boolean is_active
    }

    fraud_alerts {
        bigint id PK
        uuid customer_id FK
        uuid transfer_id FK
        bigint login_history_id FK
        varchar severity
        varchar status
        timestamp_tz created_at
        timestamp_tz reviewed_at
        varchar reviewed_by
    }

    notifications {
        bigint id PK
        uuid customer_id FK
        bigint fraud_alert_id FK
        varchar content
        varchar status
        varchar channel
        timestamp_tz created_at
    }

    audit_logs {
        bigint id PK
        uuid user_id FK
        varchar action
        varchar affected_table
        varchar affected_record_id
        text old_value
        text new_value
        timestamp_tz created_at
    }

    users ||--o{ user_roles : "has"
    roles ||--o{ user_roles : "assigns"
    users ||--o| customers : "owns"
    users ||--o{ devices : "registers"
    users ||--o{ login_histories : "performs"
    devices ||--o{ login_histories : "associated"
    users ||--o{ audit_logs : "creates"

    customers ||--o| individual_customers : "subtypes"
    customers ||--o| business_customers : "subtypes"
    customers ||--o{ kyc_profiles : "submits"
    customers ||--o{ bank_accounts : "holds"
    customers ||--o{ beneficiaries : "adds"
    customers ||--o{ transfers : "initiates"
    customers ||--o{ saving_deposits : "owns"
    customers ||--o{ fraud_alerts : "triggers"
    customers ||--o{ notifications : "receives"

    bank_accounts ||--o{ transfers : "debited_by"
    bank_accounts ||--o{ transactions : "changes"
    bank_accounts ||--o{ balance_snapshots : "snapshotted"
    bank_accounts ||--o{ saving_deposits : "funding_source"

    transfers ||--o{ transactions : "records"
    transfers ||--o| fraud_alerts : "raises"
    login_histories ||--o| fraud_alerts : "raises"
    fraud_alerts ||--o{ notifications : "dispatches"
    saving_products ||--o{ saving_deposits : "applies"
```
