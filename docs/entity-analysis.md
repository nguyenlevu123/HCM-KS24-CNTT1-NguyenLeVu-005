# RIKKEI DIGITAL BANK - CORE ENTITY ANALYSIS & DATABASE DESIGN

Tài liệu phân tích thực thể cơ sở dữ liệu chi tiết cho hệ thống Ngân hàng số Rikkei Digital Bank.

---

## 1. Thiết Kế Các Quyết Định Nghiệp Vụ Đặc Thù (Design Decisions)

### Quyết định 1: Cấu trúc Customer (Bảng Cha - Bảng Con)
* **Lựa chọn:** Tách biệt thành 3 bảng: `customers` (chứa các thông tin chung của khách hàng), `individual_customers` (thông tin cá nhân như CMND/CCCD, ngày sinh, giới tính) và `business_customers` (thông tin doanh nghiệp như mã số thuế, GPKD, tên công ty).
* **Mối quan hệ:** Quan hệ 1:1 giữa bảng cha `customers` và bảng con `individual_customers` / `business_customers`.
* **Lý do:** Khách hàng cá nhân và doanh nghiệp có các trường dữ liệu hoàn toàn khác biệt. Thiết kế này giúp loại bỏ các trường rỗng (`NULL`) diện rộng nếu gom chung 1 bảng, đồng thời hỗ trợ mở rộng các nghiệp vụ đặc thù cho từng loại khách hàng sau này.

### Quyết định 2: Tách biệt Transfer và Transaction
* **Lựa chọn:** Tách biệt thành hai thực thể độc lập.
  * `transfers`: Đại diện cho yêu cầu chuyển tiền từ góc nhìn người dùng (có tài khoản nguồn, tài khoản đích, ngân hàng đích, hình thức chuyển khoản Napas/Swift/Internal, OTP xác thực, trạng thái duyệt).
  * `transactions`: Thực thể kế toán ghi sổ cái (Core Ledger). Mỗi giao dịch chuyển khoản thành công sẽ tạo ra các giao dịch ghi sổ (ví dụ: một giao dịch trừ tiền tài khoản gửi, một giao dịch cộng tiền tài khoản nhận).
* **Lý do:** Đảm bảo tính minh bạch kiểm toán. Một transfer có thể bị thất bại hoặc bị từ chối (chưa tạo ra transaction), hoặc một transfer có thể sinh ra nhiều dòng transaction hạch toán (phí chuyển khoản, tiền chuyển).

### Quyết định 3: Lưu trữ lịch sử hiệu lực cho Transfer Fee Rules và Interest Rate Rules
* **Lựa chọn:** Bảng `transfer_fee_rules` và `interest_rate_rules` sử dụng cột `effective_from` (bắt đầu hiệu lực) và `effective_to` (hết hiệu lực) kiểu TIMESTAMP WITH TIME ZONE.
* **Lý do:** Phục vụ kiểm toán tài chính. Khi tính toán lãi suất tiết kiệm cho các kỳ hạn cũ hoặc kiểm tra phí của một giao dịch trong quá khứ, hệ thống phải đối chiếu đúng quy tắc phí/lãi suất áp dụng tại thời điểm giao dịch đó xảy ra chứ không phải quy tắc hiện tại.

### Quyết định 4: Sử dụng Balance Snapshots để tính Số dư bình quân tháng
* **Lựa chọn:** Bảng `balance_snapshots` lưu lại số dư cuối ngày của từng tài khoản thanh toán.
* **Lý do:** Để kiểm tra điều kiện miễn phí giao dịch (số dư bình quân tháng >= 10.000.000 VND), hệ thống sẽ tính trung bình cộng số dư cuối ngày từ bảng snapshot của tháng trước đó. Cách này tối ưu hiệu năng truy vấn hơn rất nhiều so với việc quét và tính toán lại từ đầu hàng triệu dòng log transaction trong cả tháng.

---

## 2. Quy Tắc Dữ Liệu & Bảo Mật (Data Rules & Security)

1. **Kiểu tiền tệ:** Tuyệt đối dùng kiểu `DECIMAL(19, 4)` để lưu trữ tiền tệ. Không dùng `double` hoặc `float` để tránh sai số làm tròn của số thập phân dấu phẩy động.
2. **Kiểu thời gian:** Tất cả các trường ngày giờ bắt buộc dùng `TIMESTAMP WITH TIME ZONE` để lưu múi giờ chuẩn xác, phục vụ đồng bộ hệ thống đa quốc gia/vùng miền.
3. **Mã hóa mật khẩu:** Mật khẩu của `users` chỉ lưu hash bằng thuật toán mã hóa mạnh **BCrypt** kèm theo muối tự sinh (Salt). Không bao giờ lưu bản rõ.
4. **Mã hóa thông tin KYC nhạy cảm:** Số CCCD/CMND, số hộ chiếu trong `individual_customers` và các API key ngoại vi phải được mã hóa đối xứng (AES-256) ở tầng database hoặc che thông tin (masking) khi hiển thị ra log/màn hình (ví dụ: `0312******89`).
5. **Bảo mật OTP:** Mã OTP được lưu trong bảng `transfers` dưới dạng băm (hashing - SHA256) kèm thời gian hết hạn (`otp_expired_at`). Không lưu plaintext.
6. **Tính bất biến của dữ liệu tài chính (Immutability):** Các bảng `transactions` (sổ cái) và `audit_logs` được cấu hình phân quyền chỉ cho phép `INSERT` (Append-only). Cấm hoàn toàn quyền `UPDATE` hoặc `DELETE` ở mức cơ sở dữ liệu đối với người dùng thông thường hoặc ứng dụng. Mọi chỉnh sửa số dư sai lệch phải được thực hiện thông qua giao dịch bù trừ (Reversal Transaction) có ghi log đối soát rõ ràng.
7. **Soft Delete (Xóa mềm):** Áp dụng cột `deleted_at` (TIMESTAMP WITH TIME ZONE) cho các thực thể danh mục như `beneficiaries`, `saving_products` để tránh lỗi khóa ngoại đối với các giao dịch cũ đã liên kết.

---

## 3. Phân Tích Chi Tiết Các Thực Thể Core (Core Entity Specs)

### 3.1. Thực thể `users`
* **Mục đích:** Lưu trữ thông tin tài khoản đăng nhập của tất cả các đối tượng truy cập hệ thống (Khách hàng, Teller, Admin).
* **Primary Key:** `id` (UUID)
* **Ràng buộc duy nhất (Unique):** `username` (VARCHAR(50)), `email` (VARCHAR(100))
* **Index cần thiết:** Index B-Tree trên cột `username` và `email` để tăng tốc độ đăng nhập.
* **Audit Fields:** `created_at`, `updated_at`, `created_by`, `updated_by`
* **Dữ liệu nhạy cảm:** `password_hash` (Lưu hash BCrypt).

### 3.2. Thực thể `roles`
* **Mục đích:** Danh mục các vai trò trong hệ thống (ví dụ: ROLE_USER, ROLE_ADMIN, ROLE_TELLER).
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Ràng buộc duy nhất (Unique):** `name` (VARCHAR(50) - e.g. "ROLE_ADMIN")

### 3.3. Thực thể `user_roles` (Bảng trung gian n-n)
* **Mục đích:** Liên kết người dùng và các vai trò (Một user có thể có nhiều role và ngược lại).
* **Primary Key:** Composite Key (`user_id`, `role_id`)
* **Foreign Keys:**
  * `user_id` -> `users(id)` (Quan hệ Many-to-One)
  * `role_id` -> `roles(id)` (Quan hệ Many-to-One)

### 3.4. Thực thể `customers`
* **Mục đích:** Thực thể cha chứa thông tin định danh chung của khách hàng.
* **Primary Key:** `id` (UUID)
* **Foreign Keys:** `user_id` -> `users(id)` (Quan hệ 1:1, một user sở hữu một hồ sơ customer).
* **Enum phù hợp:** `customer_type` (INDIVIDUAL, BUSINESS), `status` (PENDING, ACTIVE, LOCKED).
* **Unique Constraints:** `phone_number` (VARCHAR(15))
* **Audit Fields:** `created_at`, `updated_at`

### 3.5. Thực thể `individual_customers` (Bảng con)
* **Mục đích:** Chi tiết thông tin khách hàng cá nhân phục vụ định danh cá thể.
* **Primary Key:** `customer_id` (UUID, vừa là PK vừa là FK tham chiếu tới `customers(id)`)
* **Ràng buộc duy nhất (Unique):** `identity_number` (CCCD/CMND/Hộ chiếu) - Trường này được mã hóa AES-256.
* **Dữ liệu nhạy cảm:** `identity_number`, `full_name` (Có thể cần mã hóa hoặc masking), `birth_date`.

### 3.6. Thực thể `business_customers` (Bảng con)
* **Mục đích:** Chi tiết thông tin khách hàng doanh nghiệp.
* **Primary Key:** `customer_id` (UUID, vừa là PK vừa là FK tham chiếu tới `customers(id)`)
* **Ràng buộc duy nhất (Unique):** `tax_code` (Mã số thuế), `registration_number` (Giấy phép KD)
* **Các thuộc tính quan trọng:** `company_name` (VARCHAR(200)), `representative_name` (VARCHAR(100)).

### 3.7. Thực thể `kyc_profiles`
* **Mục đích:** Lưu thông tin hồ sơ và trạng thái xác thực danh tính KYC của khách hàng.
* **Primary Key:** `id` (UUID)
* **Foreign Keys:** `customer_id` -> `customers(id)` (Quan hệ Many-to-One, một khách hàng có thể có nhiều lượt yêu cầu duyệt KYC qua thời gian).
* **Enum phù hợp:** `kyc_status` (INITIATED, SUBMITTED, APPROVED, REJECTED), `document_type` (ID_CARD, PASSPORT).
* **Dữ liệu nhạy cảm:** `document_front_url`, `document_back_url`, `face_video_url` (Lưu link trỏ tới S3 bảo mật bằng Pre-signed URL).

### 3.8. Thực thể `bank_accounts`
* **Mục đích:** Lưu thông tin tài khoản thanh toán của khách hàng tại ngân hàng.
* **Primary Key:** `id` (UUID)
* **Ràng buộc duy nhất (Unique):** `account_number` (VARCHAR(20) - số tài khoản ngân hàng hiển thị cho khách hàng).
* **Foreign Keys:** `customer_id` -> `customers(id)` (Quan hệ Many-to-One, một khách hàng được sở hữu nhiều tài khoản thanh toán).
* **Thuộc tính tiền tệ:** `balance` (DECIMAL(19,4)), `available_balance` (DECIMAL(19,4)).
* **Enum phù hợp:** `status` (ACTIVE, FROZEN, CLOSED), `currency` (VND, USD).
* **Index cần thiết:** Unique Index trên `account_number` để tra cứu cực nhanh khi chuyển khoản.
* **Audit Fields:** `created_at`, `updated_at`, `version` (Dùng cho Lock lạc quan).

### 3.9. Thực thể `beneficiaries`
* **Mục đích:** Lưu danh bạ người thụ hưởng (danh sách tài khoản hay chuyển tiền của khách hàng).
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:** `customer_id` -> `customers(id)` (Quan hệ Many-to-One).
* **Ràng buộc duy nhất (Unique):** Composite unique trên (`customer_id`, `beneficiary_account_number`).
* **Soft Delete:** `deleted_at`

### 3.10. Thực thể `transfers`
* **Mục đích:** Ghi nhận yêu cầu chuyển tiền của khách hàng và trạng thái phê duyệt/xác thực.
* **Primary Key:** `id` (UUID)
* **Foreign Keys:** 
  * `source_account_id` -> `bank_accounts(id)`
  * `customer_id` -> `customers(id)` (Người thực hiện giao dịch)
* **Thuộc tính tiền tệ:** `amount` (DECIMAL(19,4)), `fee` (DECIMAL(19,4)).
* **Enum phù hợp:** `transfer_type` (INTERNAL, NAPAS_247, SWIFT), `status` (PENDING_OTP, PENDING_APPROVAL, SUCCESS, FAILED, EXPIRED).
* **Dữ liệu nhạy cảm:** `otp_hash` (Lưu SHA-256), `otp_expired_at` (TIMESTAMP WITH TIME ZONE).

### 3.11. Thực thể `transactions`
* **Mục đích:** Lưu nhật ký giao dịch ghi sổ cái thực tế đã xảy ra đổi số dư (Core Ledger).
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:**
  * `account_id` -> `bank_accounts(id)` (Tài khoản chịu biến động số dư)
  * `transfer_id` -> `transfers(id)` (Có thể null nếu là giao dịch không qua yêu cầu chuyển khoản như trả lãi tiết kiệm, nộp tiền mặt tại quầy).
* **Thuộc tính tiền tệ:** `amount` (DECIMAL(19,4) - số âm nếu trừ tiền, số dương nếu cộng tiền), `post_balance` (DECIMAL(19,4) - số dư tài khoản ngay sau khi giao dịch kết thúc).
* **Ràng buộc an toàn:** Bảng này là **Append-only**. Cấm cập nhật.
* **Index cần thiết:** Index trên `account_id` và `created_at` để render lịch sử giao dịch nhanh.

### 3.12. Thực thể `transfer_limits`
* **Mục đích:** Lưu cấu hình hạn mức giao dịch tối đa một ngày dựa trên trạng thái KYC.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Enum phù hợp:** `kyc_status` (UNVERIFIED, VERIFIED).
* **Thuộc tính tiền tệ:** `max_amount_per_day` (DECIMAL(19,4)), `max_amount_per_transaction` (DECIMAL(19,4)).

### 3.13. Thực thể `transfer_fee_rules`
* **Mục đích:** Lưu quy tắc tính phí giao dịch của từng loại chuyển tiền.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Enum phù hợp:** `transfer_type` (INTERNAL, NAPAS_247, SWIFT).
* **Thuộc tính tiền tệ & tỉ lệ:** 
  * `flat_fee` (DECIMAL(19,4))
  * `percentage_fee` (DECIMAL(5,4) - ví dụ 0.001 ứng với 0.1%)
  * `min_fee` (DECIMAL(19,4)), `max_fee` (DECIMAL(19,4))
* **Trường kiểm toán lịch sử:** `effective_from`, `effective_to`

### 3.14. Thực thể `balance_snapshots`
* **Mục đích:** Lưu số dư cuối ngày của từng tài khoản thanh toán để phục vụ tính số dư bình quân tháng.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:** `account_id` -> `bank_accounts(id)`
* **Thuộc tính tiền tệ:** `balance` (DECIMAL(19,4))
* **Thời gian:** `snapshot_date` (DATE)

### 3.15. Thực thể `saving_products`
* **Mục đích:** Lưu danh mục các sản phẩm tiết kiệm kỳ hạn của ngân hàng.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Crucial attributes:** `term_months` (INT), `interest_rate` (DECIMAL(5,4) - ví dụ: 0.0500 tương ứng 5%/năm), `early_withdrawal_rate` (DECIMAL(5,4) - mặc định 0.0010 tương ứng 0.1%/năm).
* **Soft Delete:** `deleted_at`

### 3.16. Thực thể `saving_deposits`
* **Mục đích:** Lưu các sổ tiết kiệm thực tế mà khách hàng đã mở.
* **Primary Key:** `id` (UUID)
* **Foreign Keys:**
  * `customer_id` -> `customers(id)`
  * `source_account_id` -> `bank_accounts(id)` (Tài khoản nguồn trích tiền mở sổ và nhận tiền khi tất toán)
  * `product_id` -> `saving_products(id)`
* **Thuộc tính tiền tệ:** `deposit_amount` (DECIMAL(19,4)), `accumulated_interest` (DECIMAL(19,4)).
* **Enum phù hợp:** `status` (ACTIVE, MATURED, CLOSED).
* **Thời gian:** `start_date` (TIMESTAMP WITH TIME ZONE), `maturity_date` (TIMESTAMP WITH TIME ZONE), `closed_at` (TIMESTAMP WITH TIME ZONE).

### 3.17. Thực thể `devices`
* **Mục đích:** Quản lý danh sách thiết bị di động đã từng được đăng nhập bởi user. Phục vụ Fraud Detection.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:** `user_id` -> `users(id)`
* **Crucial attributes:** `device_fingerprint` (VARCHAR(255) - unique hash tạo từ phần cứng), `device_name` (VARCHAR(100)), `os_version` (VARCHAR(50)).
* **Audit Fields:** `created_at` (Lần đầu đăng ký), `last_used_at`

### 3.18. Thực thể `login_histories`
* **Mục đích:** Ghi nhận lịch sử đăng nhập để phát hiện các hành vi đăng nhập bất thường.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:** `user_id` -> `users(id)`
* **Crucial attributes:** `ip_address` (VARCHAR(45)), `location_city` (VARCHAR(100)), `status` (SUCCESS, FAILED), `failure_reason` (VARCHAR(255)).
* **Foreign Key hỗ trợ:** `device_id` -> `devices(id)`

### 3.19. Thực thể `fraud_rules`
* **Mục đích:** Định nghĩa các luật/ngưỡng phát hiện gian lận trong hệ thống.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Crucial attributes:** `rule_code` (VARCHAR(50) - e.g. "LARGE_TRANSFER_LIMIT"), `threshold_value` (DECIMAL(19,4)), `description` (VARCHAR(255)), `is_active` (BOOLEAN).

### 3.20. Thực thể `fraud_alerts`
* **Mục đích:** Lưu trữ các cảnh báo gian lận được sinh ra bởi Fraud Detection Engine.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:**
  * `transfer_id` -> `transfers(id)` (Null nếu cảnh báo sinh ra do đăng nhập)
  * `login_history_id` -> `login_histories(id)` (Null nếu cảnh báo sinh ra do giao dịch)
  * `customer_id` -> `customers(id)`
* **Enum phù hợp:** `severity` (LOW, MEDIUM, HIGH), `status` (PENDING_REVIEW, INVESTIGATING, CONFIRMED_FRAUD, FALSE_POSITIVE).
* **Audit Fields:** `created_at`, `reviewed_at`, `reviewed_by`.

### 3.21. Thực thể `notifications`
* **Mục đích:** Lưu thông báo gửi cho khách hàng qua ứng dụng (biến động số dư, cảnh báo bảo mật).
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:**
  * `customer_id` -> `customers(id)`
  * `fraud_alert_id` -> `fraud_alerts(id)` (Null nếu là thông báo biến động số dư thường)
* **Enum phù hợp:** `status` (SENT, READ, FAILED), `channel` (PUSH, SMS, EMAIL).

### 3.22. Thực thể `audit_logs`
* **Mục đích:** Ghi lại vết mọi hành động nhạy cảm của Teller/Admin hoặc thay đổi cấu hình hệ thống.
* **Primary Key:** `id` (BIGINT, Auto Increment)
* **Foreign Keys:** `user_id` -> `users(id)` (Người thực hiện hành động)
* **Crucial attributes:** `action` (VARCHAR(100) - ví dụ: "APPROVE_KYC"), `affected_table` (VARCHAR(50)), `affected_record_id` (VARCHAR(50)), `old_value` (TEXT - JSON dạng trước khi sửa), `new_value` (TEXT - JSON dạng sau khi sửa).
* **Ràng buộc an toàn:** Bảng này là **Append-only**. Cấm hoàn toàn cập nhật và xóa.
* **Index cần thiết:** Index trên `created_at` để tra cứu lịch sử kiểm toán nhanh.
