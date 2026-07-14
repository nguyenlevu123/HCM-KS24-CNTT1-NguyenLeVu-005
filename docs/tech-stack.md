# RIKKEI DIGITAL BANK - TECHNOLOGY STACK & ARCHITECTURE PROPOSAL

Tài liệu đề xuất và phản biện kiến trúc, công nghệ cho dự án Ngân hàng số Rikkei Digital Bank. Được thiết kế bởi Software Architect & System Analyst chuyên nghiệp trong lĩnh vực Fintech/Banking.

---

## 1. Phân Tích Bối Cảnh Nghiệp Vụ

Hệ thống Rikkei Digital Bank cần đáp ứng các nghiệp vụ cốt lõi sau:
1. **Phân loại người dùng phức tạp:** Khách hàng cá nhân, khách hàng doanh nghiệp, giao dịch viên (Teller) và quản trị viên hệ thống (Admin).
2. **Quản lý hạn mức giao dịch linh hoạt:**
   * Khách hàng chưa xác thực danh tính (Chưa KYC): Tối đa **2.000.000 VND/ngày**.
   * Khách hàng đã xác thực danh tính (Đã KYC): Tối đa **500.000.000 VND/ngày**.
3. **Sản phẩm Tiết kiệm tích lũy:**
   * Kỳ hạn 1 tháng: Lãi suất **3.0%/năm**.
   * Kỳ hạn 6 tháng: Lãi suất **5.0%/năm**.
   * Rút trước hạn: Lãi suất không kỳ hạn **0.1%/năm**.
4. **Quy tắc tính phí giao dịch chuyển khoản:** Miễn phí nếu số dư bình quân tháng của tài khoản lớn hơn hoặc bằng **10.000.000 VND**. Ngược lại, áp dụng các chiến lược phí tương ứng với từng hình thức chuyển khoản (Internal, Napas247, Swift).
5. **Hệ thống Phát hiện gian lận thời gian thực (Real-time Fraud Detection):**
   * Giám sát đăng nhập từ thiết bị/vị trí mới lạ.
   * Giám sát các giao dịch chuyển tiền giá trị lớn bất thường.
   * Tự động tạm giữ giao dịch nghi ngờ để kiểm tra thủ công.
   * Gửi thông báo tức thời (Push Notification) về thiết bị di động của khách hàng.

---

## 2. Bảng Đề Xuất Công Nghệ (Technology Stack)

| Tầng / Thành phần | Công nghệ | Mục đích | Lý do chọn | Nhược điểm | Phương án thay thế |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Web Frontend** | React.js (TypeScript) | Giao diện cho Web Banking của khách hàng và Cổng quản trị của Teller/Admin. | - Hệ sinh thái component cực kỳ phong phú.<br>- Phù hợp xây dựng các Single Page Application (SPA) phản hồi nhanh.<br>- Cộng đồng lập trình viên rất lớn. | SEO kém hơn SSR (nhưng Web Banking không quá quan trọng SEO). | Angular, Vue.js |
| **Mobile App** | Flutter | Ứng dụng di động (iOS/Android) cho khách hàng cá nhân/doanh nghiệp. | - Single codebase cho cả iOS và Android giúp phát triển nhanh.<br>- Hiệu năng mượt mà nhờ cơ chế render trực tiếp (skia/impeller).<br>- Nhiều thư viện bảo mật phần cứng tốt. | File cài đặt (.apk/.ipa) nặng hơn ứng dụng Native thuần. | React Native, Swift/Kotlin Native |
| **Backend** | Java 21 & Spring Boot 3.4+ | Core API xử lý nghiệp vụ, quản lý tài khoản, giao dịch, và tích hợp hệ thống. | - Tính an toàn dữ liệu, đa luồng vượt trội.<br>- Spring Boot cung cấp sẵn các starter cho Banking (Security, Web, Data JPA).<br>- Java 21 có Virtual Threads giúp tối ưu hóa xử lý IO đồng thời cực tốt. | - Tốn RAM khi khởi động.<br>- Thời gian startup chậm hơn Go/Node.js. | Kotlin (Micronaut), Go (Golang) |
| **Security** | Spring Security, JWT, OAuth2 / OIDC | Xác thực, phân quyền người dùng và bảo mật API. | - Tích hợp chặt chẽ với Spring Boot.<br>- Chuẩn hóa xác thực đa kênh (Web/Mobile) qua JWT.<br>- Hỗ trợ cấu hình phân quyền tinh chi tiết (RBAC). | Cấu hình phức tạp, dễ tạo lỗ hổng nếu thiếu kinh nghiệm cấu trúc Filter Chain. | Keycloak (IAM độc lập) |
| **Database** | PostgreSQL | Lưu trữ cơ sở dữ liệu quan hệ chính (Core Ledger, User, Account, Saving). | - Hỗ trợ giao dịch ACID cực kỳ nghiêm ngặt.<br>- Có cơ chế MVCC mạnh mẽ.<br>- Hỗ trợ dữ liệu kiểu JSONB tốt nếu cần lưu dynamic schema. | Khó scale ngang (horizontal write scale) so với NoSQL. | Oracle Database, MySQL |
| **Cache & Session** | Redis | Cache thông tin cấu hình, OTP tạm thời, session người dùng và danh sách hạn mức. | - Tốc độ đọc ghi cực nhanh trên RAM (<1ms).<br>- Hỗ trợ tốt các cấu trúc dữ liệu phong phú (Hash, Set, Sorted Set). | Dữ liệu có nguy cơ mất nếu RAM bị crash (cần cấu hình AOF/RDB). | Memcached, Hazelcast |
| **Event Streaming** | Apache Kafka | Trục liên kết dữ liệu sự kiện (Event-driven bus) giữa Core và các dịch vụ Fraud/Notification. | - Throughput cực cao, độ trễ thấp.<br>- Khả năng lưu trữ và Replay sự kiện độc đáo.<br>- Đảm bảo thứ tự sự kiện theo Partition Key. | Vận hành và giám sát Cluster rất phức tạp. | RabbitMQ, ActiveMQ |
| **Fraud Detection Engine** | Apache Flink | Phân tích dòng sự kiện giao dịch thời gian thực để phát hiện gian lận. | - Xử lý Stream cực mạnh với độ trễ tính bằng mili-giây.<br>- Hỗ trợ State Management và Windowing rất mạnh để tính toán tần suất giao dịch đột biến. | Chi phí hạ tầng cao, đường cong học tập dốc. | Kafka Streams, Spark Streaming |
| **Notification Service** | Firebase Cloud Messaging (FCM) | Gửi thông báo Push Notification tức thời đến thiết bị Mobile/Web. | - Hoàn toàn miễn phí, độ ổn định cực cao.<br>- Tích hợp dễ dàng trên cả Android và iOS. | Phụ thuộc vào hạ tầng của Google, có thể bị chặn ở một số mạng doanh nghiệp thắt chặt. | OneSignal, Amazon SNS |
| **Object Storage** | MinIO (On-Premise) / AWS S3 | Lưu trữ tài liệu hồ sơ KYC, hóa đơn giao dịch, sao kê định kỳ dạng PDF. | - Chuẩn hóa API S3.<br>- Tải và lưu tệp lớn cực tốt, giải phóng dung lượng cho CSDL quan hệ. | Đòi hỏi bảo mật chặt chẽ ở tầng phân quyền URL (Pre-signed URL) để tránh lộ hồ sơ KYC. | Ceph, AWS S3 |
| **Logging** | ELK Stack (Elasticsearch, Logstash, Kibana) | Thu thập, lưu trữ và phân tích log tập trung. | - Khả năng tìm kiếm log full-text siêu nhanh.<br>- Kibana hỗ trợ trực quan hóa biểu đồ log lỗi rất trực quan. | Chiếm dụng tài nguyên RAM/CPU rất lớn. | OpenSearch, Grafana Loki |
| **Monitoring** | Prometheus & Grafana | Thu thập các chỉ số hệ thống (JVM Metrics, System load, HTTP status codes) và hiển thị dashboard. | - Tiêu chuẩn công nghiệp cho Kubernetes/Docker.<br>- Hỗ trợ cảnh báo linh hoạt qua Slack, Telegram. | Prometheus sử dụng cơ chế Pull, có thể gặp khó khăn trong một số cấu hình mạng phức tạp. | Datadog, Dynatrace |
| **Distributed Tracing** | OpenTelemetry & Jaeger | Theo dõi dấu vết các request đi qua các module/service khác nhau. | - Giúp tìm điểm nghẽn (bottleneck) hiệu năng dễ dàng.<br>- Chuẩn hóa mã nguồn mở, không bị vendor lock-in. | Đóng góp thêm độ trễ nhỏ vào request và tăng dung lượng lưu trữ vết. | Zipkin, AWS X-Ray |
| **Container & Orchestration** | Docker & Kubernetes (K8s) | Đóng gói mã nguồn và tự động điều phối, vận hành ứng dụng. | - Đảm bảo môi trường nhất quán từ Dev đến Prod.<br>- Tự động scale-out/in ứng dụng dựa trên tải CPU/RAM. | Phức tạp trong vận hành K8s Cluster, đòi hỏi kỹ sư DevOps chuyên môn cao. | Docker Swarm, Nomad |
| **CI/CD** | GitLab CI / GitHub Actions | Tự động hóa kiểm thử, build và deploy code (Continuous Integration / Continuous Deployment). | - Tích hợp sẵn với kho lưu trữ mã nguồn.<br>- Dễ viết script pipeline dưới dạng YAML. | Cần đầu tư cấu hình và quản lý các server runner riêng để đảm bảo tốc độ build. | Jenkins |
| **Secret Management** | HashiCorp Vault | Quản lý an toàn các API Key, Database credentials, JWT Secret. | - Mã hóa dữ liệu tĩnh nhạy cảm.<br>- Cung cấp cơ chế cấp phát mật khẩu động và xoay vòng tự động. | Tạo thêm một điểm phụ thuộc trọng yếu (Single Point of Failure) nếu Vault bị sập thì Core App không khởi động được. | AWS Secrets Manager |
| **Testing Framework** | JUnit 5, Mockito, Testcontainers, Gatling | Viết unit test, integration test (với database ảo) và test hiệu năng (load test). | - Testcontainers giúp chạy database Postgres/Redis thật trong Docker khi chạy Integration Test, loại bỏ mock ảo.<br>- Gatling mô phỏng hàng chục ngàn user đồng thời bằng ngôn ngữ Scala/Java cực nhẹ. | Viết Integration test thật mất nhiều thời gian chạy hơn Unit Test. | JMeter, ArchUnit |

---

## 3. Phản Biện Thiết Kế Kiến Trúc (Architectural Debates & Critiques)

### 3.1. Phân Tích Kiến Trúc MVP: Modular Monolith vs. Microservices

Một sai lầm kinh điển của các startup fintech hoặc dự án ngân hàng mới là áp dụng kiến trúc Microservices ngay từ ngày đầu tiên (Day 1). Đối với phiên bản MVP (Minimum Viable Product) của Rikkei Digital Bank, chúng tôi **đề xuất sử dụng kiến trúc Modular Monolith** cho các nghiệp vụ cốt lõi, đồng thời tách biệt dịch vụ phụ trợ qua kiến trúc **Event-driven**.

#### Thiết Kế Modular Monolith Cho MVP:
* **Các module đặt chung trong một Deployable Unit (Single JAR/Container) nhưng phân tách bằng Package và ranh giới code nghiêm ngặt:**
  * `com.rikkei.hackathon.user` (Quản lý User, Teller, Admin)
  * `com.rikkei.hackathon.customer` (Hồ sơ Khách hàng Cá nhân/Doanh nghiệp)
  * `com.rikkei.hackathon.kyc` (Quản lý hồ sơ xác thực KYC và hạn mức giao dịch tương ứng)
  * `com.rikkei.hackathon.account` (Quản lý Tài khoản thanh toán, số dư tài khoản)
  * `com.rikkei.hackathon.transfer` (Giao dịch chuyển khoản trong nước Napas, Swift, nội bộ)
  * `com.rikkei.hackathon.saving` (Sản phẩm Tiết kiệm, Kỳ hạn, Tính toán lãi suất rút trước hạn)
* **Các dịch vụ tách biệt chạy độc lập (do đặc thù tải hoặc xử lý I/O không đồng bộ):**
  * `Fraud Detection Service` (Cần xử lý luồng dữ liệu liên tục thời gian thực với tài nguyên CPU/RAM lớn)
  * `Notification Service` (Xử lý tác vụ I/O chậm khi gọi tới FCM API, tránh làm nghẽn Core Transaction)

#### Bảng So Sánh Chi Tiết:

| Tiêu Chí | Modular Monolith (Đề Xuất Cho MVP) | Microservices (Không Khuyên Dùng Cho MVP) |
| :--- | :--- | :--- |
| **Độ Phức Tạp Phát Triển** | **Thấp.** Code nằm chung một repository (Monorepo), dễ định nghĩa Interface gọi trực tiếp trong JVM, không cần xử lý Network Call. | **Cao.** Phải quản lý API Gateway, Service Discovery, mã lỗi mạng, Retry logic, và Circuit Breaker. |
| **Chi Phí Vận Hành** | **Thấp.** Chỉ cần chạy 1 hoặc 2 instances của ứng dụng Core cùng với DB Postgres và Redis. | **Rất cao.** Phải vận hành hàng chục container độc lập, tốn tài nguyên RAM hệ thống cho overhead của từng Service. |
| **Deploy & CI/CD** | **Đơn giản.** Chỉ build 1 file JAR duy nhất và deploy lên server. | **Rất phức tạp.** Cần quản lý versioning API độc lập, deploy điều phối chéo giữa các service, dễ gặp lỗi xung đột phiên bản. |
| **Gỡ Lỗi (Debugging)** | **Dễ dàng.** Lập trình viên chạy ứng dụng ngay trên IDE cá nhân, trace log tuần tự một luồng xử lý từ đầu đến cuối. | **Cực khó.** Phải sử dụng Log tập trung và Distributed Tracing để map vết giao dịch đi qua nhiều ranh giới mạng. |
| **Khả Năng Scale (Scalability)** | **Khá.** Scale toàn bộ ứng dụng Core lên nhiều instance bằng Load Balancer. | **Tốt.** Scale riêng lẻ service bị quá tải (ví dụ: chỉ scale service Transfer khi có đợt khuyến mãi). |
| **Giao Dịch Phân Tán (Distributed Transaction)** | **Không có.** Sử dụng Transaction cục bộ của Spring `@Transactional` đảm bảo ACID tuyệt đối ở tầng Database. | **Rất phức tạp.** Phải áp dụng Saga Pattern hoặc 2-Phase Commit (2PC) để đảm bảo tính nhất quán giữa các Database độc lập. |
| **Nhất Quán Dữ Liệu (Consistency)** | **Nhất quán mạnh mẽ (Strong Consistency).** Đọc và ghi dữ liệu đồng thời trên cùng một cơ sở dữ liệu quan hệ Postgres. | **Nhất quán sau (Eventual Consistency).** Gây rủi ro lớn đối với các giao dịch tài chính nếu thiếu cơ chế đồng bộ hoặc bù trừ (Compensating Transactions). |

---

### 3.2. So Sánh Giải Pháp Event Streaming: Apache Kafka vs. RabbitMQ

Hệ thống Real-time Fraud Detection và Notification cần liên kết chặt chẽ với Core Banking mà không được gây ảnh hưởng đến hiệu năng của luồng chuyển khoản gốc.

#### Bảng So Sánh Công Nghệ:

| Tính Năng | Apache Kafka (Lựa Chọn Cho Fraud Detection) | RabbitMQ (Lựa Chọn Cho Task Đơn Giản) |
| :--- | :--- | :--- |
| **Kiến Trúc Hoạt Động** | Pull-based (Consumer chủ động kéo dữ liệu). Dựa trên cơ chế Commit Log phân tán. | Push-based (Broker chủ động đẩy dữ liệu đến Consumer). Dựa trên Smart Broker / Dumb Consumer. |
| **Throughput (Băng thông)** | **Cực kỳ lớn** (hàng triệu message/giây). | **Trung bình** (vài chục ngàn message/giây). |
| **Lưu Trữ & Replay Sự Kiện** | **Có.** Message được lưu trữ vĩnh viễn trên đĩa cứng theo cấu hình Retention Time. Cho phép replay log từ quá khứ khi cần debug hoặc tính toán lại state. | **Không/Hạn chế.** Message sau khi được consumer xác nhận (ACK) sẽ bị xóa khỏi queue để giải phóng dung lượng. |
| **Stream Processing** | **Hỗ trợ mạnh mẽ** thông qua các thư viện đi kèm như Kafka Streams, KSQL, tích hợp hoàn hảo với Apache Flink. | Không hỗ trợ xử lý luồng dữ liệu liên tục phức tạp. Chỉ có chức năng định tuyến cơ bản. |
| **Độ Phức Tạp Định Tuyến** | Đơn giản. Định tuyến dựa trên Topic và Partition Key. | Phức tạp, linh hoạt cao. Có nhiều loại Exchange (Direct, Fanout, Topic, Headers). |
| **Vận Hành** | Phức tạp. Cần quản lý ZooKeeper hoặc KRaft mode, quản lý Partitions, Replicas và Rebalancing. | Đơn giản, dễ cài đặt và chạy ngay lập tức. |

#### Đánh Giá Nghiệp Vụ Phát Hiện Gian Lận (Fraud Detection):
* **Lý do chọn Apache Kafka:** Phát hiện gian lận thời gian thực yêu cầu hệ thống phải tính toán liên tục các thống kê trượt (sliding windows), ví dụ: *"Số lần đăng nhập từ IP khác nhau trong vòng 5 phút qua"* hoặc *"Tổng số tiền chuyển khoản của khách hàng này trong 1 giờ qua có vượt 80% hạn mức KYC hay không"*.
* Apache Kafka cùng cơ chế lưu trữ Log phân tán và khả năng liên kết với Apache Flink giúp duy trì trạng thái phân tích luồng (Stateful Stream Processing) một cách tối ưu nhất. RabbitMQ không thể đáp ứng được nghiệp vụ phân tích chuỗi sự kiện lịch sử này do cơ chế xóa dữ liệu ngay sau khi đọc.

---

### 3.3. So Sánh Hệ Quản Trị Cơ Sở Dữ Liệu: PostgreSQL vs. MongoDB

Quyết định lựa chọn cơ sở dữ liệu cho Core Ledger và tài khoản là yếu tố sống còn của một hệ thống ngân hàng số.

#### Bảng So Sánh Chi Tiết:

| Tiêu Chí | PostgreSQL (Lựa Chọn Cho Core Banking) | MongoDB (Lựa Chọn Cho Metadata/Log) |
| :--- | :--- | :--- |
| **Mô Hình Dữ Liệu** | Relational (Bảng, dòng, cột, khóa ngoại, ràng buộc nghiêm ngặt). | Document-based (BSON/JSON, không schema cố định). |
| **Hỗ Trợ ACID** | **Tuyệt đối.** Đạt chuẩn ACID đầy đủ ở mọi mức độ Isolation (Read Committed, Serializable). | Hỗ trợ ACID ở mức độ đơn dòng (Single Document). Hỗ trợ giao dịch đa dòng (Multi-Document Transaction) nhưng hiệu năng kém và cấu hình phức tạp. |
| **Ràng Buộc Quan Hệ** | Cực mạnh. Bảo vệ tính toàn vẹn dữ liệu ở mức vật lý (Foreign Keys, Unique Constraints, Cascade). | Không hỗ trợ khóa ngoại ở tầng database. Ràng buộc phải tự code ở tầng ứng dụng (Application Level). |
| **Giao Dịch Tài Chính** | **Phù hợp hoàn hảo.** Đảm bảo tiền trừ ở tài khoản nguồn phải được cộng đúng vào tài khoản đích trong cùng một block transaction vật lý. | Không khuyên dùng cho Core Ledger tài chính do nguy cơ mất nhất quán khi hệ thống chịu tải cao hoặc phân mảnh mạng. |
| **Tính Linh Hoạt Schema** | Trung bình. Thay đổi cấu trúc bảng cần chạy script Migration (`ALTER TABLE`). Tuy nhiên Postgres hỗ trợ cột `JSONB` để lưu dynamic data rất tốt. | **Rất cao.** Dễ dàng thêm bớt thuộc tính của object mà không cần thực hiện migration. |
| **Báo Cáo & Audit** | Hỗ trợ truy vấn SQL phức tạp, Aggregate dữ liệu đa bảng rất nhanh chóng để tính số dư bình quân tháng hoặc lập báo cáo kiểm toán. | Truy vấn aggregate phức tạp tốn tài nguyên CPU và khó tối ưu hóa index chéo. |

#### Đánh Giá Nghiệp Vụ Chuyển Tiền & Core Ledger:
* Trong ngân hàng, nguyên tắc tối thượng là **Ledger (Sổ cái) phải bất biến (Immutable/Append-Only)** và **Số dư tài khoản phải tuyệt đối chính xác**. PostgreSQL với khả năng bảo vệ giao dịch ACID mạnh mẽ là lựa chọn duy nhất đúng cho Core Ledger. 
* MongoDB chỉ có thể được sử dụng ở các cấu phần phụ trợ như lưu trữ Metadata sản phẩm, lịch sử thông báo, hoặc các sự kiện Log thô (Audit Logs thô) nơi tốc độ ghi tệp JSON nhanh quan trọng hơn sự ràng buộc quan hệ chặt chẽ.

---

## 4. Phân Tích Nhất Quán Dữ Liệu (Data Consistency)

Hệ thống ngân hàng số có hai nhóm nghiệp vụ có yêu cầu nhất quán dữ liệu hoàn toàn khác biệt:

### 4.1. Nhóm Nghiệp Vụ Yêu Cầu Nhất Quán Mạnh Mẽ (Strong Consistency)
* **Core Ledger & Cập nhật số dư tài khoản:**
  * Khi thực hiện lệnh chuyển khoản (Ví dụ chuyển 50.000.000 VND từ tài khoản A sang tài khoản B): Tài khoản A **phải** được trừ tiền và tài khoản B **phải** được cộng tiền đồng thời trong một giao dịch cơ sở dữ liệu duy nhất.
  * Nếu hệ thống sử dụng Nhất quán sau (Eventual Consistency) cho luồng này, sẽ xảy ra lỗi hiển thị: Tài khoản A đã trừ tiền nhưng tài khoản B chưa thấy tiền đâu, hoặc tệ hơn là khách hàng rút tiền tại ATM đồng thời khi thực hiện chuyển khoản dẫn đến **rút quá số dư thực tế (Double Spending)**.
  * Thiết kế hệ thống bắt buộc sử dụng cơ chế khóa bi quan (`PESSIMISTIC_WRITE`) hoặc khóa lạc quan (`OPTIMISTIC`) khi cập nhật số dư, kết hợp với tầng transaction cô lập cao nhất có thể của PostgreSQL để tránh hiện tượng Dirty Read hay Non-repeatable Read.

### 4.2. Nhóm Nghiệp Vụ Chấp Nhận Nhất Quán Sau (Eventual Consistency)
* **Thông báo biến động số dư (Notification):** Việc gửi tin nhắn SMS hoặc Push Notification đến điện thoại khách hàng có thể trễ vài giây sau khi giao dịch chuyển tiền thành công. Trải nghiệm người dùng hoàn toàn chấp nhận việc này.
* **Hệ thống phân tích báo cáo & Fraud Detection:** Các cảnh báo gian lận hoặc cập nhật báo cáo tài chính cuối ngày có thể có độ trễ nhất định. Sự kiện chuyển khoản sẽ được đẩy vào Kafka topic, các dịch vụ Fraud Engine và Analytics Service sẽ tiêu thụ sự kiện này một cách không đồng bộ (Asynchronously) để xử lý.
* **Cập nhật số dư bình quân tháng để tính toán phí:** Số dư bình quân tháng được tính toán định kỳ vào cuối ngày (Batch Job) dựa trên snapshot số dư cuối ngày, không cần cập nhật real-time theo từng giây giao dịch.

---

## 5. Kết Luận & Lộ Trình Phát Triển Kiến Trúc

### 5.1. Kiến Trúc Đề Xuất Cho Giai Đoạn MVP (Modular Monolith + Event-Driven)

```
                       [ Web Client / Mobile Client ]
                                     │
                                     ▼
                              [ API Gateway ]
                                     │
                                     ▼
        ┌─────────────────────────────────────────────────────────┐
        │                 CORE BANKING MONOLITH                   │
        │                                                         │
        │  ┌──────────────┐  ┌──────────────┐  ┌───────────────┐  │
        │  │ User Module  │  │ Customer Mod │  │ Saving Module │  │
        │  └──────────────┘  └──────────────┘  └───────────────┘  │
        │  ┌──────────────┐  ┌──────────────┐  ┌───────────────┐  │
        │  │ Account Mod  │  │ Transfer Mod │  │  KYC Module   │  │
        │  └──────────────┘  └──────────────┘  └───────────────┘  │
        └────────────────────────────┬────────────────────────────┘
                                     │
                        (Publish Transaction Event)
                                     │
                                     ▼
                             [ Apache Kafka ]
                                  ┌──┴──┐
             ┌────────────────────┘     └────────────────────┐
             ▼                                               ▼
┌───────────────────────────┐                   ┌───────────────────────────┐
│  Fraud Detection Service  │                   │   Notification Service    │
│  (Flink / Kafka Streams)  │                   │          (FCM)            │
└───────────────────────────┘                   └───────────────────────────┘
```

1. **Ứng dụng Core Banking** được thiết kế dưới dạng một khối Monolith duy nhất nhưng chia tách cấu trúc module cực kỳ rõ ràng ở tầng code (Modular Monolith) để chuẩn bị sẵn sàng cho việc bẻ tách service sau này. Sử dụng chung 1 cơ sở dữ liệu quan hệ PostgreSQL.
2. **Trục Apache Kafka** đóng vai trò là xương sống kết nối không đồng bộ. Khi có bất kỳ giao dịch tài chính hoặc hành động đăng nhập nào thành công, Core Monolith sẽ gửi một sự kiện (Event) vào Kafka.
3. Các dịch vụ phụ trợ như **Fraud Detection** và **Notification Service** sẽ lắng nghe sự kiện trên Kafka để thực thi logic nghiệp vụ riêng mà không làm tăng thời gian phản hồi (Response Time) của luồng giao dịch chính.

### 5.2. Hướng Tách Service Khi Tải Tăng (Lộ trình Microservices)
Khi số lượng người dùng và giao dịch tăng trưởng vượt quá khả năng xử lý của Modular Monolith, lộ trình bẻ tách sẽ được tiến hành như sau:
1. **Tách module Transfer & Account** ra thành `Core Ledger Microservice` riêng biệt, sử dụng database Postgres riêng. Đây là service chịu tải lớn nhất và quan trọng nhất.
2. **Tách module KYC & Customer** thành `Customer Identity Microservice` sử dụng database Postgres hoặc kết hợp NoSQL để lưu thông tin động.
3. **Áp dụng Saga Pattern (Orchestration hoặc Choreography)** thông qua Kafka để quản lý các giao dịch chuyển tiền liên dịch vụ, đảm bảo tính nhất quán dữ liệu tài chính bằng các bước bù trừ (Compensating Transactions) khi có lỗi xảy ra.

### 5.3. Rủi Ro Và Cách Giảm Thiểu
* **Rủi ro mất dữ liệu giao dịch khi hệ thống gặp sự cố:** Giảm thiểu bằng cách cấu hình ghi log giao dịch (Write-Ahead Logging - WAL) của PostgreSQL lên các ổ đĩa SSD NVMe có tính năng dự phòng dữ liệu vật lý (RAID 10) và cơ chế replication Active-Passive liên tục sang các database standby.
* **Rủi ro sập mạng phân tán (Split-brain / Network Partition):** Khi tách service, các sự kiện chuyển khoản có thể bị duplicate. Khắc phục bằng cách thiết kế các API nhận sự kiện có tính **Idempotent (Luỹ đẳng)** bằng cách kiểm tra mã giao dịch độc nhất (`transaction_id`) trước khi xử lý ghi sổ.
