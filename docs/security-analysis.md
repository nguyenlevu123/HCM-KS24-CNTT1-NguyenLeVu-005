# PHÂN TÍCH ROOT CAUSE & KIẾN TRÚC SPRING SECURITY

Tài liệu phân tích chuyên sâu về vấn đề lỗi phân quyền ban đầu của hệ thống, vai trò của các filter trong Spring Security và lý do lựa chọn giải pháp kiến trúc chuẩn hóa.

---

## 1. Lỗi Ban Đầu & Hiện Tượng

### Lỗi Thiết Kế Ban Đầu
Trong thiết kế ban đầu, `JwtAuthenticationFilter` (là một custom filter) tự thực hiện nhiệm vụ kiểm tra quyền `ROLE_ADMIN` dựa trên URI của request (ví dụ: các request bắt đầu bằng `/api/admin/**`). Khi người dùng không có quyền admin truy cập các URI này, filter đã tự ý ném ra ngoại lệ:
```java
throw new AccessDeniedException("Access Denied");
```

### Hiện Tượng Gặp Phải
Khi chạy ứng dụng hoặc kiểm thử, thay vì nhận được phản hồi lỗi JSON dạng HTTP 403 Forbidden như mong đợi, hệ thống trả về mã lỗi **HTTP 500 Internal Server Error** kèm theo stack trace hoặc thông tin lỗi hệ thống.

---

## 2. Phân Tích Root Cause & Filter Chain

Để hiểu lý do tại sao ngoại lệ `AccessDeniedException` ném ra từ custom filter lại dẫn đến lỗi HTTP 500, ta cần xem xét thứ tự hoạt động của Spring Security Filter Chain.

### Thứ Tự Các Filter Quan Trọng
Khi một request đi qua Security Filter Chain, thứ tự thực thi (rút gọn) thông thường như sau:

```mermaid
graph TD
    Request --> CustomFilter[1. JwtAuthenticationFilter]
    CustomFilter --> SecContext[Thiết lập SecurityContext]
    SecContext --> ExTranslation[2. ExceptionTranslationFilter]
    ExTranslation --> AuthFilter[3. AuthorizationFilter / FilterSecurityInterceptor]
    AuthFilter --> Controller[4. DispatcherServlet / Controller]
```

1. **Custom Filter (`JwtAuthenticationFilter`):** Xác thực người dùng thông qua Bearer token.
2. **`ExceptionTranslationFilter`:** Filter này chịu trách nhiệm bắt các ngoại lệ bảo mật (`AuthenticationException` và `AccessDeniedException`) phát sinh từ các filter nằm phía sau nó hoặc từ controller, sau đó chuyển giao cho `AuthenticationEntryPoint` hoặc `AccessDeniedHandler` xử lý.
3. **`AuthorizationFilter` (hoặc `FilterSecurityInterceptor` ở bản cũ):** Đứng sau `ExceptionTranslationFilter`. Filter này thực hiện phân quyền (Authorization) thực tế dựa trên cấu hình bảo mật (ví dụ: cấu hình `.hasRole("ADMIN")` trong `SecurityConfig`).
4. **Tầng Controller / Business Logic:** Xử lý nghiệp vụ sau khi đã qua tất cả các filter bảo mật thành công.

### Giải Thích Nguyên Nhân Gây Lỗi
* Do `JwtAuthenticationFilter` được cấu hình đứng **trước** `UsernamePasswordAuthenticationFilter` và do đó đứng **trước** cả `ExceptionTranslationFilter` lẫn `AuthorizationFilter`.
* Khi `JwtAuthenticationFilter` ném ra `AccessDeniedException`, ngoại lệ này xảy ra **trước** khi request đi tới `ExceptionTranslationFilter`. 
* Vì `ExceptionTranslationFilter` chưa được thực thi nên nó không thể bắt (`catch`) được ngoại lệ này. Ngoại lệ sẽ lan truyền ngược về phía servlet container (Tomcat) và được coi như một lỗi không được xử lý ở tầng ứng dụng (Unhandled Runtime Exception), dẫn tới phản hồi mặc định **HTTP 500 Internal Server Error**.

---

## 3. Vai Trò Của ExceptionTranslationFilter

`ExceptionTranslationFilter` đóng vai trò cầu nối dịch thuật các ngoại lệ bảo mật thành các phản hồi HTTP tương ứng:

* **Đối với `AuthenticationException` (Lỗi xác thực):**
  * Filter nhận diện người dùng chưa được định danh thành công.
  * Nó sẽ xóa sạch Security Context (nếu có) và gọi tới cấu hình `AuthenticationEntryPoint` để bắt đầu quy trình yêu cầu xác thực (trả về 401 Unauthorized và yêu cầu người dùng gửi thông tin đăng nhập).
  
* **Đối với `AccessDeniedException` (Lỗi phân quyền):**
  * **Trường hợp 1 (Người dùng ẩn danh - Anonymous):** Nếu người dùng chưa xác thực nhưng bị lỗi phân quyền, filter sẽ coi như lỗi xác thực và kích hoạt `AuthenticationEntryPoint`.
  * **Trường hợp 2 (Người dùng đã xác thực):** Nếu người dùng đã đăng nhập thành công nhưng không có các quyền (roles/authorities) cần thiết để truy cập tài nguyên (ví dụ: USER truy cập trang ADMIN), filter sẽ chuyển giao cho `AccessDeniedHandler` để trả về phản hồi 403 Forbidden.

---

## 4. Phân Biệt HTTP 401 (Unauthorized) & HTTP 403 (Forbidden)

Việc thiết kế hệ thống ngân hàng số đòi hỏi sự phân định rõ ràng giữa hai trạng thái này để bảo vệ tài nguyên an toàn và cung cấp trải nghiệm tốt cho người dùng:

| Đặc Điểm | HTTP 401 Unauthorized | HTTP 403 Forbidden |
| :--- | :--- | :--- |
| **Ý nghĩa** | Chưa được xác thực danh tính (Who are you?). | Đã xác thực danh tính nhưng không có quyền truy cập (You don't have permission). |
| **Tình huống xảy ra** | - Thiếu header Authorization.<br>- Bearer token trống.<br>- Token không hợp lệ/sai chữ ký.<br>- Token hết hạn.<br>- Token thiếu subject. | - Token hợp lệ nhưng role của user là `USER` trong khi tài nguyên yêu cầu role `ADMIN`. |
| **Cách xử lý chuẩn** | Chuyển lỗi cho `CustomAuthenticationEntryPoint` và trả về JSON lỗi 401. | Chuyển lỗi cho `CustomAccessDeniedHandler` và trả về JSON lỗi 403. |

---

## 5. Tại Sao Không Dùng Try-Catch Trong Filter Để Tự Trả Về Lỗi Phân Quyền?

Một số nhà phát triển thường sử dụng giải pháp tình thế là thêm khối lệnh `try-catch` trong filter để bắt `AccessDeniedException` và tự ghi phản hồi lỗi trực tiếp ra stream của `HttpServletResponse`. Tuy nhiên, đây là một **bad practice** (phương án tồi) vì các lý do sau:

1. **Sai lệch trách nhiệm (Violation of Single Responsibility Principle):**
   * Filter xác thực (`JwtAuthenticationFilter`) chỉ nên chịu trách nhiệm duy nhất là **định danh** người dùng (xác định token đúng hay sai, ai đang đăng nhập). 
   * Việc quyết định ai được vào đâu là nhiệm vụ của **tầng phân quyền** (`AuthorizationFilter`) và cấu hình bảo mật.
2. **Khó bảo trì và mở rộng:**
   * Nếu ném ngoại lệ phân quyền hoặc tự xử lý lỗi trong filter, ta sẽ phải hardcode các đường dẫn URL hoặc logic phân quyền trực tiếp trong mã Java của filter. Khi thay đổi phân quyền đường dẫn, ta phải sửa code ở nhiều nơi.
3. **Phản hồi không đồng nhất:**
   * Việc tự định dạng phản hồi JSON thủ công trong filter dễ dẫn đến sai lệch cấu trúc dữ liệu so với cơ chế xử lý lỗi tập trung của Spring Security và Spring MVC, gây khó khăn cho việc tích hợp phía Client.
4. **Bỏ qua cơ chế chuẩn của Spring Security:**
   * Spring Security cung cấp các giao diện cực mạnh như `AccessDeniedHandler` và `AuthenticationEntryPoint`. Bỏ qua chúng làm giảm tính bảo mật, mất đi khả năng tích hợp linh hoạt với các hệ thống logging/audit tập trung.

---

## 6. Giải Pháp Kiến Trúc Chuẩn Hóa

Hệ thống đã được thiết kế lại theo đúng mô hình chuẩn của Spring Security:

```
[Request]
   │
   ▼
1. JwtAuthenticationFilter
   ├── Đọc JWT từ header
   ├── Xác thực chữ ký & Expiration
   ├── Nếu hợp lệ: Trích xuất username & roles -> Set SecurityContext
   └── Nếu lỗi JWT (Hết hạn, sai chữ ký, trống):
         └── Clear SecurityContext -> Gọi CustomAuthenticationEntryPoint -> Dừng Filter
   │
   ▼
2. ExceptionTranslationFilter
   │
   ▼
3. AuthorizationFilter (Spring Security SecurityConfig)
   ├── Cấu hình phân quyền động: /api/admin/** -> hasRole("ADMIN")
   └── Kiểm tra quyền từ SecurityContext
         └── Nếu thiếu quyền -> Ném AccessDeniedException -> Bị bắt bởi filter 2 -> Chuyển sang CustomAccessDeniedHandler
   │
   ▼
4. Controller Endpoint (Thực thi logic khi đã an toàn)
```

* **JwtAuthenticationFilter** chỉ làm 1 việc: Xác thực token và nạp Authentication vào `SecurityContext`.
* **SecurityConfig** quản lý toàn bộ cấu hình phân quyền (Authorization) tập trung tại một nơi duy nhất.
* **CustomAuthenticationEntryPoint** xử lý tập trung tất cả các lỗi 401.
* **CustomAccessDeniedHandler** xử lý tập trung tất cả các lỗi 403.
* **ErrorResponse** là DTO duy nhất định dạng cấu trúc JSON lỗi thống nhất cho toàn bộ hệ thống.
