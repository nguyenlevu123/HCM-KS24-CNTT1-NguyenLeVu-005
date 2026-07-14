# HACKATHON AI – ĐỀ 005  
## RIKKEI DIGITAL BANK: REFACTORING, SPRING SECURITY VÀ THIẾT KẾ HỆ THỐNG

Dự án thực hiện ba nhóm nhiệm vụ của Hackathon AI Đề 005:

1. Tái cấu trúc module chuyển khoản theo SOLID và Strategy Pattern.
2. Điều tra lỗi Spring Security trả HTTP 500 thay vì HTTP 403 và chuẩn hóa JSON 401/403.
3. Đề xuất Tech Stack, phân tích Entity và thiết kế ERD cho Rikkei Digital Bank.

---

## 1. THÔNG TIN THÍ SINH

| Nội dung | Thông tin |
|---|---|
| Họ và tên | **Nguyễn Lê Vũ** |
| Mã sinh viên | **N24DTCN094** |
| Mã đề | **005** |
| Tên repository | `N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005` |
| Java | **21** |
| Spring Boot | **4.1.0** |
| Build Tool | **Gradle Groovy + Gradle Wrapper** |
| Hệ điều hành phát triển | **Windows** |

---

## 2. TỔNG QUAN BÀI TOÁN

### 2.1. Phần 1 – Tái cấu trúc hệ thống chuyển khoản

`TransferService` ban đầu vừa kiểm tra số dư, lựa chọn công thức phí bằng chuỗi `if-else`, cập nhật hai tài khoản, gửi OTP và đồng bộ Core Banking. Thiết kế này làm một class đảm nhận quá nhiều trách nhiệm, khó kiểm thử và khó mở rộng khi xuất hiện loại chuyển khoản mới.

### 2.2. Phần 2 – Debugging Spring Security

`JwtAuthenticationFilter` ban đầu tự kiểm tra quyền truy cập `/api/admin/**` và ném `AccessDeniedException`. Ngoại lệ phát sinh tại custom filter trước tầng xử lý phân quyền chuẩn, khiến hệ thống có thể trả HTTP 500 thay vì HTTP 403 JSON.

### 2.3. Phần 3 – Phân tích và thiết kế hệ thống

Rikkei Digital Bank cần quản lý nhiều nhóm người dùng, tài khoản, KYC, chuyển khoản, tiết kiệm, hạn mức, phí giao dịch, thiết bị đăng nhập và phát hiện gian lận thời gian thực. Thiết kế phải cân bằng giữa strong consistency cho dữ liệu tài chính và khả năng mở rộng cho các tác vụ bất đồng bộ.

---

## 3. MỤC TIÊU KỸ THUẬT

- Áp dụng **Single Responsibility Principle** để tách kiểm tra dữ liệu, tính phí, OTP và Core Banking.
- Áp dụng **Open/Closed Principle** và **Strategy Pattern** để mở rộng thuật toán phí mà không sửa `TransferService`.
- Dùng `BigDecimal` thay cho `double` đối với dữ liệu tiền tệ.
- Sử dụng `TransferType` enum thay cho chuỗi tự do.
- Phân biệt đúng **Authentication** và **Authorization** trong Spring Security.
- Trả lỗi bảo mật thống nhất bằng `CustomAuthenticationEntryPoint`, `CustomAccessDeniedHandler` và `ErrorResponse`.
- Đề xuất kiến trúc thực tế, ưu tiên **Modular Monolith cho MVP**, có lộ trình chuyển sang event-driven/microservices khi tải tăng.
- Thiết kế Entity và ERD bảo đảm các ràng buộc PK, FK, unique, audit và bảo vệ dữ liệu nhạy cảm.
- Viết unit test và integration test để xác minh nghiệp vụ và mã phản hồi HTTP.

---

# 4. PHẦN 1 – TÁI CẤU TRÚC HỆ THỐNG CHUYỂN KHOẢN

## 4.1. Các vấn đề của code ban đầu

| Vấn đề | Ảnh hưởng |
|---|---|
| Nhiều `if-else` theo `transferType` | Mỗi loại phí mới đều phải sửa `TransferService`, vi phạm OCP |
| Dùng `String` cho loại chuyển khoản | Dễ sai chính tả, không được kiểm tra tại compile time |
| Dùng `double` cho tiền | Có nguy cơ sai số dấu phẩy động |
| Chỉ kiểm tra `amount` | Có thể đủ tiền chuyển nhưng không đủ `amount + fee` |
| Gửi OTP và đồng bộ Core Banking trong cùng class | Vi phạm SRP, khó mock và kiểm thử |
| Dùng `RuntimeException` chung | Không thể hiện rõ nguyên nhân nghiệp vụ |
| Không kiểm tra null, số tiền âm/0, tài khoản trùng | Dễ tạo giao dịch không hợp lệ |

## 4.2. Kiến trúc sau khi tái cấu trúc

Các thành phần chính:

| Thành phần | Trách nhiệm |
|---|---|
| [`TransferService`](src/main/java/com/rikkei/hackathon/refactoring/service/TransferService.java) | Điều phối toàn bộ use case chuyển khoản |
| [`TransferValidator`](src/main/java/com/rikkei/hackathon/refactoring/service/TransferValidator.java) | Kiểm tra tài khoản, số tiền, loại giao dịch và số dư |
| [`FeeStrategy`](src/main/java/com/rikkei/hackathon/refactoring/strategy/FeeStrategy.java) | Hợp đồng chung cho thuật toán tính phí |
| [`InternalFeeStrategy`](src/main/java/com/rikkei/hackathon/refactoring/strategy/InternalFeeStrategy.java) | Tính phí chuyển khoản nội bộ |
| [`Napas247FeeStrategy`](src/main/java/com/rikkei/hackathon/refactoring/strategy/Napas247FeeStrategy.java) | Tính phí NAPAS 247 theo ngưỡng |
| [`SwiftFeeStrategy`](src/main/java/com/rikkei/hackathon/refactoring/strategy/SwiftFeeStrategy.java) | Tính phí SWIFT theo tỷ lệ và phí cố định |
| [`FeeStrategyFactory`](src/main/java/com/rikkei/hackathon/refactoring/factory/FeeStrategyFactory.java) | Lập chỉ mục strategy bằng `EnumMap<TransferType, FeeStrategy>` |
| [`OtpService`](src/main/java/com/rikkei/hackathon/refactoring/service/OtpService.java) | Abstraction xác thực OTP |
| [`CoreBankingService`](src/main/java/com/rikkei/hackathon/refactoring/service/CoreBankingService.java) | Abstraction đồng bộ giao dịch với Core Banking |
| Các custom exception | Biểu diễn rõ lỗi số dư, tài khoản, số tiền, OTP và loại giao dịch |

### Sơ đồ thành phần

```mermaid
graph LR
    TS[TransferService] --> TV[TransferValidator]
    TS --> FF[FeeStrategyFactory]
    FF --> I[InternalFeeStrategy]
    FF --> N[Napas247FeeStrategy]
    FF --> S[SwiftFeeStrategy]
    TS --> OTP[OtpService]
    TS --> CORE[CoreBankingService]
```

## 4.3. Strategy Pattern tính phí

Công thức phí được triển khai đúng theo đề:

| Loại chuyển khoản | Công thức |
|---|---|
| `INTERNAL` | `0 VND` |
| `NAPAS_247`, số tiền `< 2.000.000` | `2.000 VND` |
| `NAPAS_247`, số tiền `>= 2.000.000` | `5.000 VND` |
| `SWIFT` | `amount × 5% + 50.000 VND` |

Interface chung:

```java
public interface FeeStrategy {
    TransferType getSupportedType();
    BigDecimal calculateFee(BigDecimal amount);
}
```

`FeeStrategyFactory` nhận danh sách strategy qua constructor, phát hiện strategy trùng loại và trả đúng implementation theo `TransferType`. `TransferService` không chứa `if-else` lựa chọn công thức phí.

## 4.4. Luồng xử lý chuyển khoản

```mermaid
sequenceDiagram
    participant Client
    participant TransferService
    participant Validator as TransferValidator
    participant Factory as FeeStrategyFactory
    participant OTP as OtpService
    participant Core as CoreBankingService

    Client->>TransferService: processTransfer(...)
    TransferService->>Validator: validateRequest(...)
    TransferService->>Factory: getStrategy(transferType)
    Factory-->>TransferService: FeeStrategy
    TransferService->>TransferService: fee = calculateFee(amount)
    TransferService->>Validator: validateSufficientBalance(amount + fee)
    TransferService->>OTP: verifyOtp(otp)
    TransferService->>TransferService: debit source / credit destination
    TransferService->>Core: synchronize(transaction)
    Core-->>TransferService: completed
    TransferService-->>Client: Transaction SUCCESS
```

Thứ tự này bảo đảm OTP được xác thực và số dư đủ cả tiền chuyển lẫn phí trước khi thay đổi số dư.

## 4.5. Khả năng mở rộng

Để thêm loại chuyển khoản mới:

1. Bổ sung giá trị vào `TransferType`.
2. Tạo class mới implement `FeeStrategy`.
3. Đánh dấu class là Spring component nếu dùng dependency injection.
4. Không sửa logic điều phối trong `TransferService` và không thêm nhánh `if-else` vào factory.

## 4.6. Ngoại lệ nghiệp vụ

- `InsufficientBalanceException`
- `InvalidAccountException`
- `InvalidOtpException`
- `InvalidTransferAmountException`
- `UnsupportedTransferTypeException`

Các exception riêng giúp test rõ ràng hơn và cho phép tầng API ánh xạ sang mã lỗi phù hợp trong giai đoạn phát triển tiếp theo.

## 4.7. Kiểm thử Phần 1

Các nhóm test liên quan:

- `FeeStrategyFactoryTest`: 7 test.
- `TransferServiceTest`: 8 test.
- `TransferValidatorTest`: 11 test.
- `InternalFeeStrategyTest`: 4 test.
- `Napas247FeeStrategyTest`: 5 test.
- `SwiftFeeStrategyTest`: 5 test.

Tổng cộng Phần 1 có **40 test** kiểm tra công thức phí, dữ liệu biên, validation, lựa chọn strategy, OTP và Core Banking.

## 4.8. Phân tích lỗi/điểm chưa tối ưu của AI và cách khắc phục

Trong vòng lặp phân tích đầu tiên, các rủi ro quan trọng được phát hiện gồm:

- Kiểm tra số dư chỉ dựa trên `amount` thay vì `amount + fee`.
- Có thể tiếp tục sử dụng `double`, không phù hợp cho tiền tệ.
- Dùng `String` để lựa chọn loại giao dịch.
- Trộn OTP và Core Banking trong service cốt lõi.

Prompt review tiếp theo yêu cầu AI kiểm tra lại công thức, validation và dependency. Kết quả được chỉnh thành `BigDecimal`, `TransferType`, `totalDebit = amount.add(fee)`, constructor injection và các interface riêng cho hệ thống ngoài.

Một điểm cần phân biệt rõ: code hiện tại **xác thực OTP** trong `processTransfer()` thay vì gửi OTP. Cách hiểu nghiệp vụ là OTP đã được gửi ở bước khởi tạo yêu cầu; phương thức này chỉ hoàn tất giao dịch sau khi người dùng nhập OTP. Ở hệ thống production nên tách rõ `OtpSender` và `OtpVerifier` hoặc hai use case riêng.

## 4.9. Giới hạn hiện tại của bản demo

Bản demo thao tác trên object `Account` trong bộ nhớ và gọi `CoreBankingService` sau khi thay đổi số dư. Khi triển khai thực tế cần:

- Lưu cập nhật số dư và bản ghi giao dịch trong một database transaction.
- Dùng optimistic/pessimistic locking để tránh hai giao dịch đồng thời làm âm số dư.
- Dùng Outbox Pattern, idempotency key, retry và Dead Letter Queue cho đồng bộ Core Banking.
- Chuyển trạng thái giao dịch qua `PENDING`, `SUCCESS`, `FAILED` thay vì coi mọi bước đều thành công tức thời.

---

# 5. PHẦN 2 – DEBUGGING VÀ XỬ LÝ LỖI SPRING SECURITY

## 5.1. Hiện tượng ban đầu

Người dùng có token hợp lệ nhưng không có `ROLE_ADMIN` truy cập `/api/admin/**`. Hệ thống mong đợi:

```http
HTTP/1.1 403 Forbidden
Content-Type: application/json
```

Nhưng custom JWT filter tự ném `AccessDeniedException`, khiến ngoại lệ không được chuyển thành JSON 403 theo cơ chế chuẩn và có thể trở thành HTTP 500.

## 5.2. Root Cause

`JwtAuthenticationFilter` được chèn trước `UsernamePasswordAuthenticationFilter`. Nếu filter này tự kiểm tra URL/role và ném `AccessDeniedException` trước `ExceptionTranslationFilter`, exception không nằm trong vùng xử lý của `ExceptionTranslationFilter`. Nó lan ra servlet container như một lỗi chưa được xử lý.

`@ControllerAdvice` cũng không phải giải pháp phù hợp vì lỗi phát sinh trong servlet filter chain trước `DispatcherServlet` và controller.

## 5.3. Giải pháp đã triển khai

- [`JwtAuthenticationFilter`](src/main/java/com/rikkei/hackathon/security/filter/JwtAuthenticationFilter.java) chỉ đọc Bearer token, parse claims, chuẩn hóa roles và nạp `Authentication` vào `SecurityContextHolder`.
- [`SecurityConfig`](src/main/java/com/rikkei/hackathon/security/config/SecurityConfig.java) quản lý phân quyền tập trung:
  - `/api/public/**` → `permitAll()`
  - `/api/user/**` → `USER` hoặc `ADMIN`
  - `/api/admin/**` → `ADMIN`
  - endpoint còn lại → `authenticated()`
- [`CustomAuthenticationEntryPoint`](src/main/java/com/rikkei/hackathon/security/handler/CustomAuthenticationEntryPoint.java) trả lỗi 401.
- [`CustomAccessDeniedHandler`](src/main/java/com/rikkei/hackathon/security/handler/CustomAccessDeniedHandler.java) trả lỗi 403.
- [`ErrorResponse`](src/main/java/com/rikkei/hackathon/security/dto/ErrorResponse.java) thống nhất cấu trúc JSON.
- [`JwtService`](src/main/java/com/rikkei/hackathon/security/service/JwtService.java) sử dụng JJWT 0.13.0 và secret đọc từ cấu hình.

```mermaid
graph TD
    R[Request] --> J[JwtAuthenticationFilter]
    J -->|Token hợp lệ| C[SecurityContext]
    J -->|Token lỗi| E401[CustomAuthenticationEntryPoint - 401]
    C --> ET[ExceptionTranslationFilter]
    ET --> A[AuthorizationFilter]
    A -->|Đủ quyền| CT[Controller]
    A -->|Thiếu quyền| E403[CustomAccessDeniedHandler - 403]
```

## 5.4. JSON lỗi thống nhất

### HTTP 401

```json
{
  "timestamp": "2026-07-14T00:00:00Z",
  "status": 401,
  "error": "UNAUTHORIZED",
  "message": "Authentication is required to access this resource",
  "path": "/api/user/profile"
}
```

Khi token hết hạn, trống, sai chữ ký hoặc thiếu subject, `message` phản ánh nguyên nhân tương ứng nhưng không trả token, secret hoặc stack trace.

### HTTP 403

```json
{
  "timestamp": "2026-07-14T00:00:00Z",
  "status": 403,
  "error": "FORBIDDEN",
  "message": "You do not have permission to access this resource",
  "path": "/api/admin/dashboard"
}
```

## 5.5. Phân biệt 401 và 403

| Trường hợp | Mã HTTP | Thành phần xử lý |
|---|---:|---|
| Không có token tại endpoint được bảo vệ | 401 | `CustomAuthenticationEntryPoint` |
| Token trống, hết hạn, malformed hoặc sai chữ ký | 401 | `JwtAuthenticationFilter` chuyển sang `AuthenticationEntryPoint` |
| Token hợp lệ nhưng thiếu role | 403 | `CustomAccessDeniedHandler` |
| Token hợp lệ và đủ role | Request tiếp tục | Controller |

## 5.6. Vì sao không chỉ dùng `try-catch` trong Filter

Không nên dùng `try-catch` để tự xử lý **phân quyền** trong JWT filter vì:

1. JWT filter chỉ nên làm Authentication; Authorization thuộc `SecurityConfig` và `AuthorizationFilter`.
2. Hard-code URL/role trong filter làm code khó mở rộng.
3. Tự ghi JSON ở nhiều nơi gây response không thống nhất.
4. Bỏ qua `AuthenticationEntryPoint` và `AccessDeniedHandler` là bỏ qua extension point chuẩn của Spring Security.
5. Khối catch quá rộng có thể bắt nhầm exception từ controller hoặc filter phía sau.

Việc bắt exception vẫn cần thiết quanh bước **parse/validate JWT**, nhưng phạm vi nên hẹp và chỉ chuyển lỗi token sang `AuthenticationEntryPoint`.

## 5.7. Kiểm thử Phần 2

- `JwtServiceTest`: 6 test.
- `JwtAuthenticationTest`: 11 test.

Các trường hợp chính:

- Endpoint public không cần token.
- Endpoint bảo vệ thiếu token trả 401.
- Bearer token trống trả 401.
- Token sai định dạng, hết hạn hoặc sai chữ ký trả 401.
- Token thiếu subject trả 401.
- `USER` truy cập endpoint user thành công.
- `USER` truy cập endpoint admin trả 403.
- `ADMIN` truy cập endpoint admin thành công.
- Response là JSON thống nhất.

## 5.8. Phân tích lỗi/điểm chưa tối ưu của AI và cách khắc phục

Giải pháp tình thế dễ xuất hiện ở vòng đầu là bao toàn bộ filter bằng `try-catch` và tự trả JSON. Sau khi phản biện, logic phân quyền được chuyển về `SecurityConfig`, 401/403 được giao cho handler chuẩn và DTO lỗi được dùng chung.

Hướng cải thiện tiếp theo đối với code hiện tại là đặt `filterChain.doFilter(request, response)` **ngoài** khối bắt lỗi parse JWT. Điều này ngăn một `IllegalArgumentException` phát sinh từ controller phía sau bị hiểu nhầm là token không hợp lệ và bị đổi thành HTTP 401.

Phân tích chi tiết: [`docs/security-analysis.md`](docs/security-analysis.md).

---

# 6. PHẦN 3 – PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG

## 6.1. Bối cảnh nghiệp vụ

Hệ thống hỗ trợ:

- Khách hàng cá nhân, khách hàng doanh nghiệp, Teller và Admin.
- KYC và hạn mức giao dịch theo trạng thái xác minh.
- Chuyển khoản INTERNAL, NAPAS 247 và SWIFT.
- Quy tắc miễn/thu phí dựa trên số dư bình quân tháng.
- Sản phẩm tiết kiệm tích lũy và xử lý rút trước hạn.
- Phát hiện gian lận dựa trên thiết bị, vị trí, tần suất và giá trị giao dịch.
- Tạm giữ giao dịch nghi ngờ, thông báo tức thời và audit log.

## 6.2. Tech Stack đề xuất

| Tầng | Công nghệ đề xuất | Vai trò |
|---|---|---|
| Web Frontend | React + TypeScript | Web Banking và cổng quản trị |
| Mobile | Flutter | Ứng dụng iOS/Android dùng chung codebase |
| Backend | Java 21 + Spring Boot | Nghiệp vụ tài chính, Security, API |
| Kiến trúc MVP | Modular Monolith | Giảm độ phức tạp vận hành, giữ ranh giới module rõ ràng |
| Database giao dịch | PostgreSQL | ACID, transaction, locking, constraint và strong consistency |
| Cache | Redis | Cache, rate limit, session/OTP ngắn hạn nếu cần |
| Event Streaming | Apache Kafka | Fraud detection, notification, audit/event processing |
| API Gateway | Spring Cloud Gateway/Kong | Routing, throttling, policy và quan sát lưu lượng |
| Security | Spring Security, JWT/OAuth2 | Authentication và Authorization |
| Monitoring | Prometheus + Grafana | Metrics và alerting |
| Logging | ELK/OpenSearch Stack | Log tập trung và truy vấn sự cố |
| Tracing | OpenTelemetry | Distributed tracing khi tách service |
| Container | Docker | Chuẩn hóa môi trường triển khai |
| Orchestration | Kubernetes ở giai đoạn cần scale | High availability và autoscaling |
| CI/CD | GitHub Actions/GitLab CI | Build, test, scan và deploy tự động |
| Secret Management | Vault/KMS/Secret Manager | Bảo vệ khóa JWT và credential |

Tài liệu đầy đủ: [`docs/tech-stack.md`](docs/tech-stack.md).

## 6.3. Nhất quán dữ liệu

### Strong consistency

Các nghiệp vụ phải nằm trong ACID transaction:

- Ghi nợ tài khoản nguồn.
- Ghi có tài khoản nhận.
- Ghi ledger/transaction.
- Kiểm tra hạn mức.
- Chuyển trạng thái giao dịch quan trọng.

PostgreSQL phù hợp hơn document database cho Core Ledger vì hỗ trợ transaction, constraint, locking và truy vấn quan hệ rõ ràng.

### Eventual consistency

Các tác vụ có thể xử lý bất đồng bộ:

- Push notification, email, SMS.
- Cập nhật dashboard và báo cáo.
- Phân tích hành vi dài hạn.
- Đồng bộ hệ thống phụ trợ không làm thay đổi số dư ngay lập tức.

Để không mất hoặc xử lý trùng sự kiện cần Outbox Pattern, idempotent consumer, retry có backoff và Dead Letter Queue.

## 6.4. Nhận xét phản biện

Tôi đồng ý với PostgreSQL, Redis và Spring Boot cho giai đoạn đầu vì đây là stack phù hợp với dữ liệu tài chính, năng lực đội Java và yêu cầu kiểm thử. Tôi không đồng ý triển khai toàn bộ microservices và Kubernetes ngay từ MVP vì làm tăng chi phí DevOps, distributed transaction và khả năng xảy ra lỗi mạng.

Phương án phù hợp là **Modular Monolith có ranh giới module rõ ràng**, tích hợp Kafka cho các luồng thật sự cần bất đồng bộ. Khi tải tăng, có thể tách Fraud Detection, Notification, Audit và Reporting thành service riêng trước; Core Ledger chỉ tách khi đã có yêu cầu scale và năng lực vận hành tương ứng.

## 6.5. Danh sách 22 Entity cốt lõi

| Nhóm | Entity |
|---|---|
| Identity & Access | `users`, `roles`, `user_roles` |
| Customer | `customers`, `individual_customers`, `business_customers`, `kyc_profiles` |
| Account & Transfer | `bank_accounts`, `beneficiaries`, `transfers`, `transactions` |
| Limit & Fee | `transfer_limits`, `transfer_fee_rules`, `balance_snapshots` |
| Savings | `saving_products`, `saving_deposits` |
| Device & Login | `devices`, `login_histories` |
| Fraud & Notification | `fraud_rules`, `fraud_alerts`, `notifications` |
| Audit | `audit_logs` |

Các quyết định thiết kế chính:

- `customers` là bảng cha; `individual_customers` và `business_customers` là subtype.
- `transfers` lưu yêu cầu/chuyển trạng thái nghiệp vụ; `transactions` lưu biến động tài khoản.
- `bank_accounts.version` hỗ trợ optimistic locking.
- CCCD/giấy tờ KYC cần mã hóa hoặc tokenization; mật khẩu và OTP chỉ lưu hash.
- `transfer_fee_rules` cần khoảng hiệu lực để không làm mất lịch sử chính sách.
- `balance_snapshots` hỗ trợ tính số dư bình quân tháng.

Phân tích chi tiết: [`docs/entity-analysis.md`](docs/entity-analysis.md).

## 6.6. ERD

Mã Mermaid: [`docs/erd_code.md`](docs/erd_code.md).

[![ERD Rikkei Digital Bank](docs/image.png)](docs/image.png)

> Ảnh hiện tại trong repository có tên `docs/image.png`. Có thể đổi thành `docs/erd_diagram.png` trước khi nộp để tên file thể hiện rõ nội dung, đồng thời cập nhật lại đường dẫn tại mục này.

## 6.7. Phân tích lỗi/điểm chưa tối ưu của AI và cách khắc phục

Đề xuất kiến trúc ban đầu có xu hướng đưa Microservices, Kafka, Kubernetes và nhiều thành phần phân tán vào ngay từ đầu. Cách tiếp cận này đáp ứng khả năng mở rộng nhưng có nguy cơ over-engineering đối với MVP.

Prompt phản biện yêu cầu AI so sánh Modular Monolith với Microservices, Kafka với RabbitMQ và PostgreSQL với MongoDB. Sau phản biện, phương án được điều chỉnh thành:

- Modular Monolith cho MVP.
- PostgreSQL làm nguồn dữ liệu giao dịch chính.
- Redis cho cache/rate limit.
- Kafka chỉ dành cho các luồng sự kiện có giá trị rõ ràng.
- Kubernetes triển khai khi tải và số service đủ lớn.

---

# 7. HƯỚNG DẪN CHẠY DỰ ÁN

## 7.1. Yêu cầu môi trường

- JDK 21.
- Git.
- Không cần cài Gradle global vì dự án đã có Gradle Wrapper.

Kiểm tra Java:

```powershell
java -version
```

## 7.2. Cấu hình JWT secret

Dự án hiện có khóa Base64 mặc định chỉ phục vụ demo. Khi chạy ngoài môi trường học tập, nên đặt biến môi trường riêng:

```powershell
$env:JWT_SECRET="YOUR_BASE64_32_BYTE_SECRET"
```

Không commit `.env`, secret production hoặc token thật lên GitHub.

## 7.3. Chạy test

```powershell
.\gradlew.bat clean test
```

Báo cáo test cục bộ được tạo tại:

```text
build/reports/tests/test/index.html
```

## 7.4. Build dự án

```powershell
.\gradlew.bat clean build
```

## 7.5. Khởi động ứng dụng

```powershell
.\gradlew.bat bootRun
```

---

# 8. KẾT QUẢ BUILD VÀ KIỂM THỬ

Kết quả được ghi nhận trong bộ test result đi kèm dự án:

| Chỉ số | Kết quả |
|---|---:|
| Tổng số test | **58** |
| Passed | **58** |
| Failed | **0** |
| Errors | **0** |
| Skipped | **0** |
| Tỷ lệ pass | **100%** |

## 8.1. Phân bố test

| Test class | Số test | Nội dung |
|---|---:|---|
| `N24Dtcn094NguyenLeVuHackathonAiDe005ApplicationTests` | 1 | Khởi tạo Spring context |
| `FeeStrategyFactoryTest` | 7 | Đăng ký và lựa chọn strategy |
| `TransferServiceTest` | 8 | Điều phối chuyển khoản, OTP, Core Banking |
| `TransferValidatorTest` | 11 | Null, amount, account và số dư |
| `InternalFeeStrategyTest` | 4 | Phí nội bộ |
| `Napas247FeeStrategyTest` | 5 | Hai ngưỡng phí NAPAS |
| `SwiftFeeStrategyTest` | 5 | Phí tỷ lệ và phí cố định |
| `JwtServiceTest` | 6 | Sinh/parse JWT và lỗi token |
| `JwtAuthenticationTest` | 11 | Integration test 401/403 và role |
| **Tổng** | **58** | **58 passed** |

---

# 9. CẤU TRÚC REPOSITORY

```text
N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/
├── src/
│   ├── main/
│   │   ├── java/com/rikkei/hackathon/
│   │   │   ├── refactoring/
│   │   │   │   ├── exception/
│   │   │   │   ├── factory/
│   │   │   │   ├── model/
│   │   │   │   ├── service/
│   │   │   │   └── strategy/
│   │   │   └── security/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── dto/
│   │   │       ├── filter/
│   │   │       ├── handler/
│   │   │       └── service/
│   │   └── resources/application.properties
│   └── test/java/com/rikkei/hackathon/
│       ├── refactoring/
│       └── security/
├── docs/
│   ├── security-analysis.md
│   ├── tech-stack.md
│   ├── entity-analysis.md
│   ├── erd_code.md
│   ├── image.png
│   └── AI_WORKLOG.md
├── gradle/wrapper/
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
├── .gitignore
└── README.md
```

## 9.1. Các file/thư mục không nên commit

- `.gradle/`
- `build/`
- `bin/`
- `.idea/`
- `*.iml`
- `*.class`
- `*.log`
- `.env`
- File chứa secret thật

---

# 10. PROMPT CHAIN ĐÃ SỬ DỤNG

Chuỗi prompt được chia thành nhiều vòng phân tích, triển khai, kiểm thử và phản biện để đáp ứng yêu cầu không sử dụng một prompt duy nhất cho toàn bộ bài.

```mermaid
graph LR
    P1[Kiểm tra dự án] --> P2[Phân tích TransferService]
    P2 --> P3[Triển khai Phần 1]
    P3 --> P4[Review và test Phần 1]
    P4 --> P5[Root Cause Security]
    P5 --> P6[Triển khai Security]
    P6 --> P7[Test Security]
    P7 --> P8[Tech Stack]
    P8 --> P9[Phản biện]
    P9 --> P10[Entity]
    P10 --> P11[ERD]
    P11 --> P12[README]
    P12 --> P13[Checklist]
    P13 --> P14[Sửa lỗi]
    P14 --> P15[Chuẩn bị GitHub]
```

<details>
<summary><strong>Prompt 1 — KIỂM TRA DỰ ÁN VÀ LẬP KẾ HOẠCH</strong></summary>

```text
Bạn là Senior Java/Spring Boot Developer và Software Architect, có kinh nghiệm về Clean Code, SOLID, Design Pattern, Spring Security và thiết kế hệ thống ngân hàng.

Hãy kiểm tra toàn bộ dự án hiện tại:

N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005

Mục tiêu của bài thi gồm:

1. Tái cấu trúc TransferService để tách logic tính phí, gửi OTP và đồng bộ Core Banking.
2. Điều tra và sửa lỗi AccessDeniedException trong JwtAuthenticationFilter khiến hệ thống trả HTTP 500 thay vì HTTP 403.
3. Đề xuất Tech Stack, phân tích Entity và thiết kế ERD.
4. Hoàn thiện báo cáo và Prompt Chain trong README.md.
5. Đảm bảo dự án build và test thành công bằng Gradle Wrapper.

Ở bước này chỉ thực hiện:

- Đọc cấu trúc thư mục hiện tại.
- Đọc build.gradle, settings.gradle và source code hiện có.
- Xác định phiên bản Java và Spring Boot.
- Kiểm tra các dependency cần thiết.
- Liệt kê những file đang có.
- Xác định những file cần tạo hoặc chỉnh sửa.
- Đề xuất kế hoạch triển khai theo từng bước.
- Không sửa code trong bước này.
- Không xóa chức năng hoặc file hiện có.
- Không tự ý thay đổi kiến trúc ngoài phạm vi đề thi.

Cuối cùng báo cáo:

1. Hiện trạng dự án.
2. Các vấn đề phát hiện.
3. Danh sách file dự kiến tạo.
4. Danh sách file dự kiến sửa.
5. Thứ tự triển khai đề xuất.
```

</details>

<details>
<summary><strong>Prompt 2 — PHÂN TÍCH TransferService</strong></summary>

```text
Dựa trên kết quả kiểm tra dự án, hãy phân tích đoạn code TransferService ban đầu sau:

public class TransferService {
    public Transaction processTransfer(
            Account fromAcc,
            Account toAcc,
            double amount,
            String transferType) {

        if (fromAcc.getBalance() < amount) {
            throw new RuntimeException("Insufficient balance");
        }

        double fee = 0;

        if (transferType.equals("INTERNAL")) {
            fee = 0;
        } else if (transferType.equals("NAPAS_247")) {
            if (amount < 2000000) {
                fee = 2000;
            } else {
                fee = 5000;
            }
        } else if (transferType.equals("SWIFT")) {
            fee = amount * 0.05 + 50000;
        }

        fromAcc.deduct(amount + fee);
        toAcc.add(amount);

        System.out.println("Sending OTP to user email...");
        System.out.println("Syncing transaction to core banking...");

        return new Transaction(
                fromAcc,
                toAcc,
                amount,
                fee,
                "SUCCESS"
        );
    }
}

Ở bước này chưa viết code. Hãy phân tích:

1. Các vi phạm Single Responsibility Principle.
2. Các vi phạm Open/Closed Principle.
3. Rủi ro khi dùng String để xác định transferType.
4. Rủi ro khi dùng double cho số tiền.
5. Rủi ro kiểm tra số dư hiện tại vì chỉ kiểm tra amount nhưng chưa tính fee.
6. Rủi ro cập nhật fromAcc thành công nhưng cập nhật toAcc hoặc Core Banking thất bại.
7. Các validation còn thiếu.
8. Những thành phần cần bóc tách.
9. Design Pattern phù hợp cho từng thành phần.
10. Kiến trúc đề xuất nhưng không over-engineering.

Đề xuất một thiết kế có thể gồm:

- TransferType enum.
- FeeStrategy interface.
- InternalFeeStrategy.
- Napas247FeeStrategy.
- SwiftFeeStrategy.
- FeeStrategyFactory hoặc Map<TransferType, FeeStrategy>.
- OtpService.
- CoreBankingService.
- TransferValidator.
- TransferService chỉ điều phối nghiệp vụ.
- Exception riêng cho lỗi nghiệp vụ.

Giải thích rõ trách nhiệm của từng class và luồng xử lý chuyển khoản sau khi refactor.
Không sửa source code trong bước này.
```

</details>

<details>
<summary><strong>Prompt 3 — TRIỂN KHAI PHẦN 1</strong></summary>

```text
Bây giờ hãy triển khai Phần 1 dựa trên kiến trúc đã phân tích.

Yêu cầu bắt buộc:

1. Tạo code trong package hoặc thư mục src/refactoring phù hợp với cấu trúc dự án.
2. Tách logic tính phí bằng Strategy Pattern.
3. Có tối thiểu các strategy:
   - INTERNAL: phí bằng 0.
   - NAPAS_247:
     + amount < 2.000.000 thì phí 2.000.
     + amount >= 2.000.000 thì phí 5.000.
   - SWIFT: amount * 5% + 50.000.
4. Sử dụng TransferType enum thay cho chuỗi truyền tự do.
5. Tách OtpService khỏi TransferService.
6. Tách CoreBankingService khỏi TransferService.
7. TransferService chỉ điều phối:
   - validation;
   - tìm chiến lược tính phí;
   - tính phí;
   - kiểm tra tổng tiền amount + fee;
   - trừ tài khoản nguồn;
   - cộng tài khoản nhận;
   - tạo Transaction;
   - gọi OTP;
   - gọi đồng bộ Core Banking.
8. Không sử dụng System.out.println trực tiếp trong TransferService.
9. Có exception nghiệp vụ rõ ràng:
   - InvalidTransferException.
   - InsufficientBalanceException.
   - UnsupportedTransferTypeException nếu cần.
10. Kiểm tra:
   - fromAcc không null;
   - toAcc không null;
   - fromAcc và toAcc không phải cùng tài khoản;
   - amount phải lớn hơn 0;
   - số dư phải đủ cả amount và fee.
11. Ưu tiên BigDecimal cho tiền tệ. Nếu thay đổi sang BigDecimal làm ảnh hưởng quá lớn tới code đề bài thì giải thích quyết định và đảm bảo phép tính chính xác.
12. Sử dụng constructor injection.
13. Không hard-code dependency bên trong TransferService.
14. Không xóa chức năng hiện có ngoài phạm vi refactor.
15. Code phải biên dịch được.

Sau khi tạo code:

- Hiển thị cấu trúc file đã tạo.
- Giải thích luồng xử lý.
- Giải thích cách thêm một loại phí mới mà không sửa TransferService.
- Chưa thực hiện Phần 2.
```

</details>

<details>
<summary><strong>Prompt 4 — VIẾT TEST VÀ PHÁT HIỆN LỖI AI Ở PHẦN 1</strong></summary>

```text
Hãy review toàn bộ code Phần 1 vừa tạo như một Senior Reviewer.

Thực hiện:

1. Kiểm tra tính đúng đắn của từng công thức phí.
2. Kiểm tra số dư phải đủ amount + fee.
3. Kiểm tra null.
4. Kiểm tra amount bằng 0 và amount âm.
5. Kiểm tra tài khoản nguồn và đích trùng nhau.
6. Kiểm tra transferType không được hỗ trợ.
7. Kiểm tra việc gọi OtpService và CoreBankingService.
8. Kiểm tra TransferService có còn vi phạm SRP hoặc OCP không.
9. Kiểm tra rủi ro làm thay đổi một tài khoản nhưng tài khoản còn lại thất bại.
10. Chỉ ra ít nhất một điểm trong lần sinh code đầu tiên chưa tối ưu hoặc có thể sai.

Sau đó:

- Sửa các vấn đề thực sự cần thiết.
- Viết unit test bằng JUnit 5.
- Dùng Mockito nếu dependency của dự án hỗ trợ.
- Test đầy đủ INTERNAL, NAPAS_247 dưới ngưỡng, NAPAS_247 bằng hoặc trên ngưỡng, SWIFT.
- Test insufficient balance.
- Test invalid amount.
- Test null account.
- Test cùng tài khoản.
- Test strategy tương ứng được sử dụng.
- Test OTP và Core Banking được gọi đúng một lần khi giao dịch thành công.
- Test OTP và Core Banking không được gọi khi validation thất bại.
- Chạy test bằng Gradle Wrapper.

Lệnh Windows:

.\gradlew.bat clean test

Nếu test hoặc compile lỗi:

- Đọc toàn bộ lỗi.
- Xác định root cause.
- Sửa đúng nguyên nhân.
- Chạy lại cho đến khi thành công.

Cuối cùng báo cáo:

1. Lỗi hoặc điểm chưa tối ưu của lần sinh code đầu tiên.
2. Cách đã khắc phục.
3. Các test đã viết.
4. Kết quả build và test.
```

</details>

<details>
<summary><strong>Prompt 5 — PHÂN TÍCH ROOT CAUSE PHẦN 2</strong></summary>

```text
Hãy phân tích lỗi Spring Security sau nhưng chưa sửa code ngay.

JwtAuthenticationFilter đang ném:

throw new AccessDeniedException("Access Denied");

khi người dùng không có ROLE_ADMIN nhưng truy cập endpoint bắt đầu bằng /api/admin.

Stack trace:

org.springframework.security.access.AccessDeniedException: Access Denied
    at com.rikkei.security.JwtAuthenticationFilter.doFilterInternal(
        JwtAuthenticationFilter.java:46
    )
    at org.springframework.web.filter.OncePerRequestFilter.doFilter(
        OncePerRequestFilter.java:119
    )

Hiện tượng:

- Kỳ vọng: HTTP 403 Forbidden và JSON chuẩn.
- Thực tế: HTTP 500 Internal Server Error.

Hãy điều tra luồng xử lý của Spring Security và trình bày:

1. Vị trí JwtAuthenticationFilter trong Security Filter Chain.
2. Vai trò của ExceptionTranslationFilter.
3. Vai trò của AccessDeniedHandler.
4. Vai trò của AuthenticationEntryPoint.
5. Sự khác nhau giữa HTTP 401 và HTTP 403.
6. Vì sao AccessDeniedException ném từ custom filter có thể không được xử lý như mong đợi.
7. Vì sao @ControllerAdvice thường không bắt được exception phát sinh trước DispatcherServlet.
8. Vì sao chỉ dùng try-catch trong doFilterInternal không phải thiết kế tốt.
9. Root Cause chính xác của lỗi HTTP 500.
10. Giải pháp chuẩn mực và tập trung trong Spring Security.

Đề xuất kiến trúc sửa lỗi gồm:

- CustomAccessDeniedHandler.
- CustomAuthenticationEntryPoint.
- SecurityFilterChain cấu hình exceptionHandling.
- JSON response thống nhất.
- Có thể dùng ObjectMapper để serialize JSON.
- Không tự phân quyền URL thủ công trong JWT filter nếu có thể dùng authorizeHttpRequests.

Chưa sửa code trong bước này.
```

</details>

<details>
<summary><strong>Prompt 6 — TRIỂN KHAI PHẦN 2</strong></summary>

```text
Dựa trên kết quả Root Cause Analysis, hãy triển khai sửa lỗi Phần 2.

Yêu cầu:

1. Chỉnh JwtAuthenticationFilter để chỉ thực hiện trách nhiệm xác thực JWT:
   - đọc Authorization header;
   - lấy Bearer token;
   - validate token;
   - đọc subject và roles;
   - tạo Authentication;
   - lưu vào SecurityContextHolder.
2. Không kiểm tra thủ công request URI /api/admin trong JwtAuthenticationFilter nếu Spring Security có thể xử lý bằng authorizeHttpRequests.
3. Phân quyền endpoint trong SecurityFilterChain:
   - /api/admin/** yêu cầu ROLE_ADMIN;
   - các endpoint công khai cấu hình permitAll phù hợp;
   - các endpoint còn lại yêu cầu authenticated nếu phù hợp với dự án.
4. Tạo CustomAccessDeniedHandler:
   - trả HTTP 403;
   - content type application/json;
   - JSON tối thiểu:
     {
       "error": "FORBIDDEN",
       "message": "Access Denied"
     }
5. Tạo CustomAuthenticationEntryPoint:
   - trả HTTP 401;
   - JSON tối thiểu:
     {
       "error": "UNAUTHORIZED",
       "message": "Authentication is required"
     }
6. Cấu hình tập trung bằng:
   exceptionHandling(exception -> exception
       .authenticationEntryPoint(...)
       .accessDeniedHandler(...)
   )
7. Không để lộ stack trace, token hoặc secret trong response.
8. Không hard-code SECRET_KEY trực tiếp trong source nếu có thể chuyển sang application configuration.
9. Nếu dùng JJWT phiên bản mới, dùng API tương thích đúng dependency hiện tại.
10. Xử lý token:
    - hết hạn;
    - sai chữ ký;
    - malformed;
    - unsupported;
    - claims không hợp lệ.
11. Token không hợp lệ phải trả 401 JSON, không được trả 500.
12. Không dùng catch(Exception) một cách mù quáng.
13. Không ghi token hoặc secret vào log.
14. Giữ code tương thích với phiên bản Spring Boot và Spring Security của dự án.
15. Tạo hoặc chỉnh đúng package src/security theo yêu cầu đề.

Sau khi sửa:

- Liệt kê các file đã tạo và sửa.
- Giải thích luồng request không đăng nhập, đăng nhập thiếu quyền và đăng nhập đủ quyền.
- Giải thích tại sao giải pháp tốt hơn try-catch trực tiếp trong Filter.
```

</details>

<details>
<summary><strong>Prompt 7 — TEST PHẦN 2 VÀ SỬA LỖI</strong></summary>

```text
Hãy kiểm tra và viết test cho Phần 2.

Các trường hợp bắt buộc:

1. Không gửi Authorization header vào endpoint yêu cầu đăng nhập:
   - trả HTTP 401;
   - trả JSON có error = UNAUTHORIZED.
2. Token hợp lệ nhưng không có ROLE_ADMIN truy cập /api/admin/**:
   - trả HTTP 403;
   - trả JSON có error = FORBIDDEN.
3. Token hợp lệ có ROLE_ADMIN:
   - request được đi tiếp.
4. Token hết hạn:
   - trả HTTP 401;
   - không trả HTTP 500.
5. Token sai chữ ký:
   - trả HTTP 401.
6. Token malformed:
   - trả HTTP 401.
7. Endpoint permitAll:
   - không yêu cầu JWT.
8. Response có content type application/json.
9. Response không chứa stack trace, secret hoặc token.
10. filterChain.doFilter không bị gọi sai số lần.

Ưu tiên sử dụng:

- JUnit 5.
- Spring Security Test.
- MockMvc.
- Mockito khi cần.

Sau đó chạy:

.\gradlew.bat clean test

Nếu lỗi:

- Đọc toàn bộ stack trace.
- Tìm root cause.
- Không bỏ test để làm build xanh.
- Không vô hiệu hóa Spring Security.
- Không thay 403 bằng 200.
- Sửa đúng nguyên nhân và chạy lại.

Cuối cùng báo cáo:

1. Test case.
2. Expected result.
3. Actual result.
4. Những lỗi phát hiện.
5. Cách khắc phục.
6. Kết quả cuối cùng.
```

</details>

<details>
<summary><strong>Prompt 8 — ĐỀ XUẤT TECH STACK PHẦN 3</strong></summary>

```text
Bạn là Solution Architect chuyên thiết kế hệ thống tài chính và ngân hàng.

Đây là yêu cầu nghiệp vụ của khách hàng:

Khách hàng yêu cầu xây dựng Rikkei Digital Bank với các nghiệp vụ chính:

- Quản lý khách hàng cá nhân, khách hàng doanh nghiệp, giao dịch viên và quản trị viên.
- Áp dụng hạn mức giao dịch theo trạng thái KYC: khách hàng chưa KYC tối đa 2.000.000 VND/ngày; khách hàng đã KYC tối đa 500.000.000 VND/ngày.
- Hỗ trợ chuyển khoản INTERNAL, NAPAS_247 và SWIFT.
- Miễn phí chuyển khoản khi số dư bình quân tháng từ 10.000.000 VND; nếu không đạt thì áp dụng quy tắc phí theo từng loại giao dịch.
- Cung cấp sản phẩm tiết kiệm tích lũy: kỳ hạn 1 tháng lãi suất 3,0%/năm; kỳ hạn 6 tháng lãi suất 5,0%/năm; rút trước hạn hưởng 0,1%/năm.
- Phân tích rủi ro và phát hiện gian lận theo thời gian thực dựa trên thiết bị, vị trí đăng nhập, tần suất và giá trị giao dịch.
- Có khả năng tạm giữ giao dịch đáng ngờ, gửi thông báo tức thời, lưu audit log và bảo đảm tính nhất quán dữ liệu tài chính.

Hãy đề xuất Tech Stack phù hợp, tập trung vào:

1. Tính nhất quán dữ liệu tài chính.
2. Phân tích rủi ro giao dịch theo thời gian thực.
3. Khả năng xử lý số lượng giao dịch lớn.
4. Tính sẵn sàng cao.
5. Khả năng mở rộng.
6. Bảo mật.
7. Audit log.
8. Monitoring và alerting.
9. Khả năng phục hồi khi một dịch vụ gặp lỗi.
10. Khả năng triển khai thực tế và chi phí vận hành.

Phân tích các lớp công nghệ:

- Frontend.
- Backend.
- API Gateway.
- Authentication và Authorization.
- Database giao dịch.
- Cache.
- Message Broker.
- Stream Processing.
- Rule Engine hoặc Fraud Detection.
- Logging.
- Monitoring.
- Distributed Tracing.
- Container.
- Orchestration.
- CI/CD.
- Secret Management.
- Backup và Disaster Recovery.

Với mỗi công nghệ, trình bày:

- Công nghệ đề xuất.
- Vai trò.
- Lý do lựa chọn.
- Ưu điểm.
- Hạn chế hoặc rủi ro.
- Phương án thay thế.

Đặc biệt giải thích:

- Vì sao dữ liệu số dư và giao dịch cần strong consistency.
- Phần nào có thể dùng eventual consistency.
- Khi nào cần transaction database.
- Khi nào nên dùng event-driven architecture.
- Cách tránh mất sự kiện hoặc xử lý trùng sự kiện.
- Idempotency.
- Outbox Pattern.
- Retry và Dead Letter Queue.
- Cách xử lý real-time fraud detection.

Cuối cùng đưa ra:

1. Tech Stack đề xuất chính.
2. Kiến trúc tổng quan.
3. Lý do thuyết phục khách hàng.
4. Rủi ro.
5. Nhận xét phản biện: phần nào nên đồng ý, phần nào cần điều chỉnh để không over-engineering.
```

</details>

<details>
<summary><strong>Prompt 9 — PHẢN BIỆN TECH STACK</strong></summary>

```text
Hãy đóng vai kiến trúc sư phản biện độc lập và review đề xuất Tech Stack vừa đưa ra.

Kiểm tra:

1. Có công nghệ nào bị over-engineering không?
2. Có công nghệ nào trùng chức năng không?
3. Hệ thống có thực sự cần microservices ngay từ đầu không?
4. Có thể bắt đầu bằng modular monolith hay không?
5. Thành phần nào bắt buộc để bảo đảm consistency?
6. Thành phần nào có thể bổ sung ở giai đoạn sau?
7. Chi phí triển khai và vận hành có hợp lý không?
8. Đội ngũ Java có đủ khả năng vận hành stack này không?
9. Giải pháp có vendor lock-in không?
10. Điểm nghẽn và single point of failure nằm ở đâu?
11. Cách triển khai MVP và lộ trình mở rộng.
12. Có đảm bảo real-time risk analysis nhưng vẫn không làm chậm giao dịch không?

Sau đó viết phần nhận xét cá nhân theo ngôi “Tôi”:

- Tôi đồng ý với những đề xuất nào.
- Tôi không hoàn toàn đồng ý với phần nào.
- Lý do.
- Phương án điều chỉnh phù hợp và thực tế hơn.

Nội dung phải đủ học thuật nhưng dễ hiểu và có thể chép vào README.md.
```

</details>

<details>
<summary><strong>Prompt 10 — PHÂN TÍCH ENTITY</strong></summary>

```text
Dựa trên nghiệp vụ khách hàng và Tech Stack đã thống nhất, hãy phân tích các Entity cốt lõi của hệ thống.

Không tạo ERD ngay trong bước này.

Với mỗi Entity, trình bày:

1. Tên Entity.
2. Mục đích nghiệp vụ.
3. Thuộc tính.
4. Kiểu dữ liệu đề xuất.
5. Primary Key.
6. Foreign Key.
7. Unique constraint.
8. Trường bắt buộc.
9. Trạng thái hoặc enum.
10. Trường audit:
    - created_at;
    - updated_at;
    - created_by;
    - updated_by;
    - version nếu cần optimistic locking.
11. Index cần thiết.
12. Dữ liệu nhạy cảm cần mã hóa hoặc che giấu.

Ưu tiên xem xét các Entity tài chính phổ biến nếu phù hợp nghiệp vụ:

- User.
- Customer.
- Account.
- Beneficiary.
- Transaction.
- Transfer.
- TransactionFee.
- OtpRequest.
- AuthenticationSession.
- Role.
- Permission.
- FraudRule.
- RiskAssessment.
- RiskAlert.
- AuditLog.
- OutboxEvent.

Không tự thêm Entity không có giá trị nghiệp vụ.

Sau đó:

- Xác định quan hệ one-to-one, one-to-many và many-to-many.
- Chỉ ra aggregate boundary.
- Chỉ ra bảng nào phải strong consistency.
- Chỉ ra dữ liệu nào có thể eventual consistency.
- Chỉ ra những thuộc tính không nên lưu trực tiếp.
- Chốt danh sách Entity cuối cùng để chuyển sang thiết kế ERD.
```

</details>

<details>
<summary><strong>Prompt 11 — TẠO ERD</strong></summary>

```text
Dựa trên danh sách Entity đã chốt, hãy tạo mã ERD bằng Mermaid erDiagram.

Yêu cầu:

1. Thể hiện đầy đủ Entity chính.
2. Thể hiện Primary Key bằng PK.
3. Thể hiện Foreign Key bằng FK.
4. Thể hiện kiểu dữ liệu.
5. Thể hiện cardinality chính xác.
6. Tên bảng và cột dùng snake_case.
7. Không đưa quá nhiều trường không cần thiết làm sơ đồ khó đọc.
8. Các quan hệ phải phù hợp với nghiệp vụ.
9. Không tạo quan hệ vòng không cần thiết.
10. RiskAssessment phải liên kết hợp lý với Transaction hoặc Transfer.
11. AuditLog phải thể hiện cách liên kết phù hợp, tránh foreign key đa hình không rõ ràng nếu không cần.
12. OutboxEvent phải thể hiện vai trò lưu sự kiện giao dịch nếu đã chọn Outbox Pattern.
13. Giải thích từng quan hệ.
14. Kiểm tra Mermaid syntax trước khi kết luận.

Sau đó:

- Tạo file docs/erd_diagram.mmd.
- Render thành docs/erd_diagram.png nếu môi trường có công cụ phù hợp.
- Nếu chưa có Mermaid CLI, không tự ý cài dependency toàn cục; hãy báo lệnh cài hoặc cách render an toàn.
- Đảm bảo README.md có thể hiển thị ảnh bằng đường dẫn tương đối:
  ![ERD](docs/erd_diagram.png)

Cuối cùng cung cấp:

1. Mã Mermaid hoàn chỉnh.
2. Danh sách Entity.
3. Giải thích quan hệ.
4. Vị trí file hình ERD.
```

</details>

<details>
<summary><strong>Prompt 12 — HOÀN THIỆN README.md</strong></summary>

```text
Hãy hoàn thiện README.md thành báo cáo nộp bài Hackathon AI Đề 005.

Thông tin sinh viên:

- Họ tên: Nguyễn Lê Vũ
- Mã sinh viên: N24DTCN094
- Mã đề: 005
- Tên repository: N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005

README.md phải có các phần:

# HACKATHON AI – ĐỀ 005

## 1. Thông tin sinh viên

## 2. Tổng quan bài toán

## 3. Mục tiêu kỹ thuật

## 4. Phần 1 – Tái cấu trúc hệ thống chuyển khoản
### 4.1 Hiện trạng
### 4.2 Vấn đề kiến trúc
### 4.3 Giải pháp đề xuất
### 4.4 Cấu trúc source code
### 4.5 Giải thích Strategy Pattern
### 4.6 Luồng chuyển khoản
### 4.7 Unit Test
### 4.8 Lịch sử Prompt
### 4.9 Phân tích lỗi AI và cách khắc phục

## 5. Phần 2 – Debugging Spring Security
### 5.1 Hiện tượng
### 5.2 Root Cause
### 5.3 Luồng xử lý Spring Security
### 5.4 Giải pháp
### 5.5 CustomAccessDeniedHandler
### 5.6 CustomAuthenticationEntryPoint
### 5.7 SecurityFilterChain
### 5.8 Vì sao không chỉ dùng try-catch trong Filter
### 5.9 Test 401 và 403
### 5.10 Lịch sử Prompt
### 5.11 Phân tích lỗi AI và cách khắc phục

## 6. Phần 3 – Phân tích và thiết kế hệ thống
### 6.1 Prompt đề xuất Tech Stack
### 6.2 Tech Stack đề xuất
### 6.3 Lý do lựa chọn
### 6.4 Nhận xét phản biện
### 6.5 Prompt phân tích Entity
### 6.6 Danh sách Entity
### 6.7 Prompt tạo ERD
### 6.8 Mã Mermaid
### 6.9 Hình ảnh ERD

## 7. Hướng dẫn chạy dự án

## 8. Kết quả build và test

## 9. Cấu trúc repository

## 10. Kết luận

Yêu cầu nội dung:

- Không viết chung chung.
- Bám sát code thực tế trong repository.
- Không ghi kết quả build thành công nếu chưa chạy lệnh.
- Không bịa test case hoặc file.
- Copy đầy đủ Prompt Chain theo thứ tự đã sử dụng.
- Với mỗi phần phải nêu ít nhất một lỗi hoặc điểm chưa tối ưu ở lần AI trả lời đầu tiên và cách khắc phục.
- Chèn các code snippet quan trọng nhưng không sao chép toàn bộ source nếu quá dài.
- Chèn ERD bằng đường dẫn tương đối.
- Viết tiếng Việt rõ ràng, học thuật và dễ đọc.
- Không xóa nội dung README có giá trị đang tồn tại; hãy hợp nhất và chuẩn hóa.
```

</details>

<details>
<summary><strong>Prompt 13 — KIỂM TRA CẤU TRÚC NỘP BÀI</strong></summary>

```text
Hãy kiểm tra toàn bộ repository theo yêu cầu nộp bài.

Cấu trúc tối thiểu cần có:

N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005
├── src
│   ├── refactoring
│   └── security
├── docs
│   ├── erd_diagram.mmd
│   └── erd_diagram.png
├── README.md
├── .gitignore
├── build.gradle
├── settings.gradle
├── gradlew
├── gradlew.bat
└── gradle
    └── wrapper

Thực hiện:

1. Kiểm tra file bắt buộc.
2. Kiểm tra package và import.
3. Kiểm tra tên class và tên file.
4. Kiểm tra .gitignore.
5. Kiểm tra không commit:
   - .gradle;
   - build;
   - out;
   - .idea;
   - *.class;
   - *.log;
   - file chứa secret.
6. Kiểm tra README có đủ:
   - mục tiêu kỹ thuật;
   - Prompt Chain;
   - phân tích lỗi AI;
   - Tech Stack;
   - phản biện;
   - Entity;
   - ERD;
   - hướng dẫn chạy;
   - kết quả test.
7. Kiểm tra không còn SECRET_KEY hard-code.
8. Kiểm tra không còn System.out.println trong code nghiệp vụ.
9. Kiểm tra không còn logic phân quyền URL thủ công không cần thiết trong JWT filter.
10. Kiểm tra ERD image mở được.
11. Kiểm tra Mermaid code hợp lệ.
12. Kiểm tra code có thể compile.

Chưa chỉnh sửa gì ở bước này. Hãy trả về checklist:

- PASS.
- FAIL.
- Cảnh báo.
- File và dòng liên quan.
- Cách khắc phục đề xuất.
```

</details>

<details>
<summary><strong>Prompt 14 — SỬA TOÀN BỘ LỖI CÒN LẠI</strong></summary>

```text
Dựa trên checklist kiểm tra cuối cùng, hãy sửa toàn bộ mục FAIL và các cảnh báo quan trọng.

Nguyên tắc:

- Không xóa chức năng đúng.
- Không bỏ test.
- Không vô hiệu hóa Spring Security.
- Không hard-code kết quả.
- Không sửa test để che lỗi production code.
- Không tự ý đổi database hoặc kiến trúc lớn.
- Chỉ sửa đúng nguyên nhân.
- Giữ code dễ đọc.
- Không để secret trong Git.
- Không tuyên bố thành công nếu chưa chạy lệnh kiểm tra.

Sau khi sửa, chạy lần lượt trên Windows:

.\gradlew.bat clean
.\gradlew.bat compileJava
.\gradlew.bat test
.\gradlew.bat build

Nếu lệnh nào lỗi:

1. Đọc toàn bộ lỗi.
2. Xác định root cause.
3. Sửa.
4. Chạy lại lệnh đó.
5. Sau khi thành công mới chuyển sang lệnh tiếp theo.

Cuối cùng báo cáo:

- File đã tạo.
- File đã sửa.
- Lỗi đã khắc phục.
- Tổng số test.
- Test pass/fail.
- Kết quả build.
- Những hạn chế còn lại.
```

</details>

<details>
<summary><strong>Prompt 15 — CHUẨN BỊ ĐẨY GITHUB</strong></summary>

```text
Hãy chuẩn bị repository để đẩy lên GitHub nhưng không tự đăng nhập hoặc tự push nếu chưa được cấp quyền.

Kiểm tra tên repository:

N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005

Thực hiện:

1. Kiểm tra git status.
2. Kiểm tra .gitignore.
3. Kiểm tra không có secret.
4. Kiểm tra không có file build hoặc IDE.
5. Kiểm tra README hiển thị đúng.
6. Kiểm tra docs/erd_diagram.png tồn tại.
7. Chạy lại test cuối cùng.
8. Đưa ra chính xác các lệnh PowerShell để:
   - git init nếu cần;
   - git add;
   - git commit;
   - đổi branch thành main;
   - thêm remote;
   - push lên GitHub.

Không chạy git push nếu chưa có URL repository hoặc chưa được người dùng cho phép.

Cuối cùng tạo checklist nộp bài:

- Repository đúng tên.
- Source Phần 1.
- Source Phần 2.
- ERD Phần 3.
- README.
- Prompt Chain.
- Phân tích lỗi AI.
- Build thành công.
- Test thành công.
- Link GitHub sẵn sàng nộp.
```

</details>

---

# 11. TÀI LIỆU CHI TIẾT

- [Phân tích Root Cause và Spring Security](docs/security-analysis.md)
- [Đề xuất Tech Stack và phản biện kiến trúc](docs/tech-stack.md)
- [Phân tích 22 Entity](docs/entity-analysis.md)
- [Mã Mermaid ERD](docs/erd_code.md)
- [Ảnh ERD](docs/image.png)
- [SecurityConfig](src/main/java/com/rikkei/hackathon/security/config/SecurityConfig.java)
- [JwtAuthenticationFilter](src/main/java/com/rikkei/hackathon/security/filter/JwtAuthenticationFilter.java)
- [TransferService](src/main/java/com/rikkei/hackathon/refactoring/service/TransferService.java)

---

# 12. HƯỚNG CẢI TIẾN

- Thu hẹp `try-catch` trong `JwtAuthenticationFilter` để không bắt exception từ downstream chain.
- Xóa secret mặc định khỏi cấu hình production; cung cấp secret qua Vault/KMS hoặc biến môi trường.
- Bổ sung implementation thật cho `OtpService` và `CoreBankingService`; hiện test sử dụng mock.
- Thêm persistence, transaction boundary và cơ chế locking cho module chuyển khoản.
- Áp dụng Outbox Pattern và idempotency cho đồng bộ Core Banking.
- Bổ sung API exception handler cho các custom exception nghiệp vụ.
- Tạo test đồng thời để kiểm tra race condition trên cùng tài khoản.
- Đổi `docs/image.png` thành `docs/erd_diagram.png` và lưu Mermaid nguồn thành `docs/erd_diagram.mmd` nếu giảng viên yêu cầu đúng tên file mẫu.

---

# 13. KẾT LUẬN

Bài làm đã tái cấu trúc logic chuyển khoản theo Strategy Pattern, tách validation và các hệ thống phụ trợ, sử dụng `BigDecimal` cho tiền tệ, đồng thời sửa luồng Spring Security để phân biệt đúng HTTP 401 và 403 với JSON thống nhất. Phần kiến trúc lựa chọn Modular Monolith cho MVP, PostgreSQL cho dữ liệu tài chính và event-driven cho các tác vụ phù hợp. Bộ test hiện có gồm **58 test và đều pass**.

Dự án cũng ghi lại đầy đủ Prompt Chain, các vòng phản biện AI và những giới hạn cần xử lý nếu phát triển từ bản demo sang hệ thống ngân hàng production.