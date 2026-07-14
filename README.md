# HACKATHON AI - ĐỀ 005: RIKKEI DIGITAL BANK SECURITY & ARCHITECTURE

Dự án Ngân hàng số Rikkei Digital Bank - Phân hệ Bảo mật Spring Security và Thiết kế Kiến trúc Hệ thống.

---

## 1. THÔNG TIN THÍ SINH
* **Họ và tên:** Nguyễn Lê Vũ
* **Mã sinh viên:** N24DTCN094
* **Mã đề:** DE_005
* **Java Version:** 21
* **Build Tool:** Gradle Groovy
* **Hệ điều hành:** Windows

---

## 2. KẾT QUẢ CHẠY TEST (TESTING METRICS)

Hệ thống đã viết đầy đủ các unit test và integration test. Kết quả thực thi lệnh kiểm tra:
```bash
.\gradlew.bat clean test
```

### Chỉ số kiểm thử:
* **Tổng số test:** **58**
* **Số test PASS:** **58**
* **Số test FAIL:** **0**
* **Số test SKIPPED:** **0**
* **Tỷ lệ thành công:** **100%**
* **Thời gian chạy test:** ~7.15 giây

### Danh sách các lớp kiểm thử:
1. `N24Dtcn094NguyenLeVuHackathonAiDe005ApplicationTests` (1 test) - Kiểm tra khởi chạy context Spring Boot.
2. `FeeStrategyFactoryTest` (7 tests) - Kiểm tra tính đúng đắn của factory chọn thuật toán tính phí.
3. `TransferServiceTest` (8 tests) - Kiểm tra nghiệp vụ chuyển khoản và OTP.
4. `TransferValidatorTest` (11 tests) - Kiểm tra hợp lệ dữ liệu giao dịch và số dư tài khoản.
5. `InternalFeeStrategyTest` (4 tests) - Kiểm tra thuật toán tính phí nội bộ.
6. `Napas247FeeStrategyTest` (5 tests) - Kiểm tra thuật toán tính phí Napas 247.
7. `SwiftFeeStrategyTest` (5 tests) - Kiểm tra thuật toán tính phí thanh toán quốc tế Swift.
8. `JwtServiceTest` (6 tests) - Kiểm tra sinh token, trích xuất claims/roles và phát hiện token hết hạn/sai chữ ký.
9. `JwtAuthenticationTest` (11 tests) - Integration test kiểm tra phân quyền URL và mã phản hồi JSON 401/403.

---

## 3. PHÂN TÍCH ROOT CAUSE (LỖI BẢO MẬT BAN ĐẦU)

* **Vấn đề:** Ban đầu, `JwtAuthenticationFilter` tự động kiểm tra role `ROLE_ADMIN` dựa trên request URI và ném `AccessDeniedException` trực tiếp từ filter này.
* **Hiện tượng:** Server trả về HTTP 500 Internal Server Error thay vì HTTP 403 Forbidden dạng JSON.
* **Nguyên nhân (Root Cause):** 
  * `JwtAuthenticationFilter` được đặt trước `UsernamePasswordAuthenticationFilter` nên nó đứng trước `ExceptionTranslationFilter` trong chuỗi filter chain.
  * Khi filter tự ném `AccessDeniedException`, ngoại lệ này xảy ra trước khi `ExceptionTranslationFilter` được kích hoạt, dẫn đến việc ngoại lệ không được bắt và trôi tự do về phía servlet container, gây ra lỗi HTTP 500.
* **Giải pháp kiến trúc đã triển khai:**
  * Di chuyển logic kiểm tra quyền (Authorization) về cấu hình tập trung trong [SecurityConfig](file:///c:/Users/ASUS/Downloads/N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/src/main/java/com/rikkei/hackathon/security/config/SecurityConfig.java) bằng `.requestMatchers().hasRole()`.
  * `JwtAuthenticationFilter` chỉ thực hiện xác thực (Authentication) và trích xuất thông tin người dùng nạp vào `SecurityContext`.
  * Xử lý lỗi 401 tập trung qua `CustomAuthenticationEntryPoint` và lỗi 403 qua `CustomAccessDeniedHandler`.
  * Định dạng thông tin phản hồi JSON đồng nhất qua `ErrorResponse`.

> Xem phân tích chi tiết tại: [security-analysis.md](file:///c:/Users/ASUS/Downloads/N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/docs/security-analysis.md)

---

## 4. CHUỖI PROMPT (PROMPT CHAIN) ĐÃ SỬ DỤNG

Để thực hiện bài thi này, thí sinh áp dụng chuỗi prompt sau theo thiết kế hệ thống tuần tự:

---
PROMPT 1 — KIỂM TRA DỰ ÁN VÀ LẬP KẾ HOẠCH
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
PROMPT 2 — PHÂN TÍCH TransferService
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
PROMPT 3 — TRIỂN KHAI PHẦN 1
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
PROMPT 4 — VIẾT TEST VÀ PHÁT HIỆN LỖI AI Ở PHẦN 1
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
PROMPT 5 — PHÂN TÍCH ROOT CAUSE PHẦN 2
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
PROMPT 6 — TRIỂN KHAI PHẦN 2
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
PROMPT 7 — TEST PHẦN 2 VÀ SỬA LỖI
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
PROMPT 8 — ĐỀ XUẤT TECH STACK PHẦN 3

Thay phần [MÔ TẢ NGHIỆP VỤ KHÁCH HÀNG] bằng nội dung nghiệp vụ đầy đủ của Phần 3 trong đề.

Bạn là Solution Architect chuyên thiết kế hệ thống tài chính và ngân hàng.

Đây là yêu cầu nghiệp vụ của khách hàng:

[MÔ TẢ NGHIỆP VỤ KHÁCH HÀNG]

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
PROMPT 9 — PHẢN BIỆN TECH STACK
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
PROMPT 10 — PHÂN TÍCH ENTITY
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
PROMPT 11 — TẠO ERD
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
PROMPT 12 — HOÀN THIỆN README.md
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
PROMPT 13 — KIỂM TRA CẤU TRÚC NỘP BÀI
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
PROMPT 14 — SỬA TOÀN BỘ LỖI CÒN LẠI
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
PROMPT 15 — CHUẨN BỊ ĐẨY GITHUB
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

### Chi tiết các bước trong chuỗi prompt:
1. **Bước 1 (Phát hiện & sửa lỗi biên dịch):** Đọc file cấu hình Gradle và source code, phát hiện ra Jackson 3 (`tools.jackson.core` thay cho `com.fasterxml.jackson.databind`) đang được Spring Boot 4.1.0 ánh xạ trên classpath. Sửa import tương ứng để biên dịch thành công.
2. **Bước 2 (Chỉnh sửa Filter bảo mật):** Cấu hình lại filter để bắt `AuthenticationException` từ các hàm con và chuyển tiếp về `AuthenticationEntryPoint`, ngăn chặn lỗi HTTP 500 do lỗi runtime không mong muốn.
3. **Bước 3 (Thiết lập Unit & Integration Test):** Viết bộ 17 test cases mới độc lập kiểm tra tất cả các tình huống: public, valid token USER/ADMIN, invalid token, empty token, expired token, missing subject token và kiểm thử các tính năng phân quyền cụ thể của MockMvc.
4. **Bước 4 (Phân tích Kiến trúc):** Đánh giá lựa chọn Modular Monolith cho MVP, phản biện việc lạm dụng Microservices, so sánh Kafka vs RabbitMQ, PostgreSQL vs MongoDB, và phân tích các yêu cầu về tính nhất quán mạnh mẽ (Strong Consistency) trong tài chính.
5. **Bước 5 (Thiết kế Cơ sở dữ liệu):** Thiết lập Entity Analysis chi tiết cho 22 bảng dữ liệu cốt lõi, bảo mật dữ liệu nhạy cảm (CCCD, OTP), và vẽ ERD chuẩn hóa bằng công cụ Mermaid.

---

## 5. CẤU TRÚC THƯ MỤC TÀI LIỆU
* Phân tích Root Cause bảo mật: [security-analysis.md](file:///c:/Users/ASUS/Downloads/N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/docs/security-analysis.md)
* Phân tích công nghệ & kiến trúc: [tech-stack.md](file:///c:/Users/ASUS/Downloads/N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/docs/tech-stack.md)
* Phân tích các bảng thực thể cơ sở dữ liệu: [entity-analysis.md](file:///c:/Users/ASUS/Downloads/N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/docs/entity-analysis.md)
* Thiết kế mã ERD Mermaid: [erd_code.md](file:///c:/Users/ASUS/Downloads/N24DTCN094_NguyenLeVu_Hackathon_AI_DE_005/docs/erd_code.md)
