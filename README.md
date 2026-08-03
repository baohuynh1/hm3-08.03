# HRM Security Demo — Đăng nhập trả về JWT

## Cấu trúc

```
hrm-security-demo/
├── pom.xml                              # + jjwt 0.9.1, jaxb-api
└── src/main/java/com/hrm/api/
    ├── HrmSecurityDemoApplication.java
    ├── config/
    │   ├── SecurityConfig.java          # + Bean AuthenticationManager
    │   └── UserSeeder.java              # Seed 2 tai khoan mau (admin/user01)
    ├── model/
    │   ├── Employee.java
    │   └── User.java
    ├── repository/
    │   └── UserRepository.java
    ├── dto/
    │   ├── LoginRequest.java            # username, password
    │   └── LoginResponse.java           # accessToken, type, username
    ├── security/
    │   ├── UserPrincipal.java
    │   ├── UserDetailServiceCustom.java
    │   └── JwtProvider.java             # MOI: tao + xac thuc JWT (jjwt 0.9.1)
    └── controller/
        ├── EmployeeController.java
        └── AuthController.java          # + POST /api/v1/auth/login (tra ve JWT)
```

## Lưu ý quan trọng: đề bài viết cú pháp Gradle, project này dùng Maven

Đề bài ghi `implementation 'io.jsonwebtoken:jjwt:0.9.1'` (cú pháp Gradle `build.gradle`), nhưng project của bạn dùng Maven (`pom.xml`). Mình đã quy đổi sang đúng cú pháp Maven, cùng version `0.9.1` như đề yêu cầu:

```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt</artifactId>
    <version>0.9.1</version>
</dependency>
```

## ⚠️ Đã thêm thêm 1 dependency KHÔNG có trong đề — vì sao?

`jjwt 0.9.1` được phát hành trước thời Java Module System (JDK 9+), bên trong dùng lớp `javax.xml.bind.DatatypeConverter` — lớp này **đã bị xóa khỏi JDK kể từ Java 11**. Chạy trên JDK 17 mà thiếu nó sẽ gặp lỗi runtime rất khó hiểu:

```
java.lang.NoClassDefFoundError: javax/xml/bind/DatatypeConverter
```

Mình đã thêm sẵn `jaxb-api` để bù lại lớp bị thiếu, tránh bạn mất thời gian debug lỗi này (đây là lỗi RẤT hay gặp với đúng bài tập dùng jjwt 0.9.1 trên JDK hiện đại):

```xml
<dependency>
    <groupId>javax.xml.bind</groupId>
    <artifactId>jaxb-api</artifactId>
    <version>2.3.1</version>
</dependency>
```

## `JwtProvider` — phần lõi

```java
public String generateToken(UserPrincipal userPrincipal) {
    Date now = new Date();
    Date expiryDate = new Date(now.getTime() + jwtExpirationMs); // +1 ngay

    String role = userPrincipal.getAuthorities().stream()
            .findFirst().map(Object::toString).orElse("USER");

    return Jwts.builder()
            .setSubject(userPrincipal.getUsername())   // Claims: username
            .claim("role", role)                        // Claims: role
            .setIssuedAt(now)
            .setExpiration(expiryDate)
            .signWith(SignatureAlgorithm.HS512, jwtSecret)
            .compact();
}
```

`app.jwt.secret` và `app.jwt.expiration-ms` được cấu hình trong `application.properties`:

```properties
app.jwt.secret=HRM_Secret_Key_2026_Khong_Duoc_Chia_Se_Cho_Ai_ItPhaiDuTuDaiDeAnToan
app.jwt.expiration-ms=86400000
```

## `AuthController.login()` — luồng xử lý

```java
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest request) {
    try {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtProvider.generateToken(userPrincipal);
        return ResponseEntity.ok(new LoginResponse(token, userPrincipal.getUsername()));
    } catch (BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Sai username hoac password"));
    }
}
```

Vì `AuthenticationManager` không còn tự động là Bean từ Spring Security 6, mình đã thêm vào `SecurityConfig`:

```java
@Bean
public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
    return config.getAuthenticationManager();
}
```

## Chuẩn bị & chạy

```sql
CREATE DATABASE hrm_db;
```

```bash
mvn clean spring-boot:run
```

## Test

**1. Đăng nhập đúng — nhận Token:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```

Kết quả mong đợi:
```json
{
  "accessToken": "eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJhZG1pbiIsInJvbGUiOiJST0xFX0FETUlOIiwiaWF0...",
  "type": "Bearer",
  "username": "admin"
}
```

**2. Đăng nhập sai — 401:**
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"sai"}'
```

**3. Kiểm chứng trên jwt.io**

Copy chuỗi `accessToken` ở bước 1, dán vào ô "Encoded" tại https://jwt.io — phần "Decoded → PAYLOAD" phải hiện ra:

```json
{
  "sub": "admin",
  "role": "ROLE_ADMIN",
  "iat": 1753...,
  "exp": 1753...
}
```

(`exp - iat` phải chênh lệch đúng `86400` giây = 1 ngày)

## Lưu ý bảo mật (đáng nói dù đề không hỏi)

- `jjwt 0.9.1` là bản khá cũ (2018) — hiện tại phiên bản mới hơn (`0.11.x` trở lên) tách API rõ ràng hơn (`Jwts.parserBuilder()`, key builder riêng cho từng thuật toán...). Đề bài chỉ định dùng bản này chắc là để khớp giáo trình, nhưng nếu làm dự án thật, nên cân nhắc nâng cấp.
- API `/login` hiện tại **CHƯA giới hạn số lần thử sai** (không có rate-limiting/lockout) — dễ bị brute-force password nếu triển khai thật.

---

# Bổ sung: JwtAuthenticationFilter — bảo vệ API bằng Token

## File mới / thay đổi

| File | Thay đổi |
|---|---|
| `security/JwtAuthenticationFilter.java` **(mới)** | `extends OncePerRequestFilter`, đọc header `Authorization: Bearer <token>`, validate, set `Authentication` vào `SecurityContextHolder` |
| `config/SecurityConfig.java` | Bỏ hẳn `httpBasic()`, thêm `sessionManagement(STATELESS)`, đăng ký `addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class)` |

## Vì sao `JwtAuthenticationFilter` KHÔNG dùng `@Component`?

Đây là điểm dễ mắc lỗi nhất khi làm bài này. Nếu đánh dấu `@Component`, Spring Boot sẽ **tự động đăng ký nó như 1 Servlet Filter toàn cục** ở tầng container (ngoài Security chain) — dẫn đến filter chạy **2 lần** cho mỗi request. Để tránh, filter được khởi tạo thủ công ngay trong `SecurityConfig`:

```java
@Bean
public JwtAuthenticationFilter jwtAuthenticationFilter() {
    return new JwtAuthenticationFilter(jwtProvider, userDetailServiceCustom);
}
```

## Luồng xử lý trong `doFilterInternal`

```
1. Doc header "Authorization: Bearer xxx.yyy.zzz"
2. jwtProvider.validateToken(token) -> kiem tra chu ky + han su dung
3. Neu hop le: jwtProvider.getUsernameFromToken(token) -> lay username
4. userDetailServiceCustom.loadUserByUsername(username) -> load lai UserPrincipal tu DB
5. Tao UsernamePasswordAuthenticationToken(userPrincipal, null, authorities)
6. SecurityContextHolder.getContext().setAuthentication(...) -> "danh dau" request nay da dang nhap
7. filterChain.doFilter(...) -> cho request di tiep
```

Nếu bước 2 thất bại (token sai/hết hạn/không có) → **không set Authentication gì cả**, request vẫn đi tiếp nhưng ở trạng thái "chưa đăng nhập" — lúc đó `authorizeHttpRequests().anyRequest().authenticated()` sẽ tự chặn lại.

## Vì sao thêm `sessionManagement(STATELESS)`?

JWT được thiết kế để **Server không cần nhớ gì cả** — mọi thông tin xác thực nằm trong chính token, Client tự gửi lại mỗi lần gọi API. Khai báo `STATELESS` là tắt hẳn cơ chế tạo `HttpSession` mặc định của Spring Security, đúng tinh thần REST API "phi trạng thái".

## Test

**1. Không có Token:**
```bash
curl -i http://localhost:8080/api/v1/employees
```
→ Kỳ vọng `403 Forbidden` (đúng "kết quả mong muốn" của đề)

**2. Đăng nhập lấy Token trước:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```
→ Copy giá trị `accessToken` trong response

**3. Gọi lại kèm Token:**
```bash
curl -i http://localhost:8080/api/v1/employees \
  -H "Authorization: Bearer eyJhbGciOiJIUzUxMiJ9...."
```
→ Kỳ vọng `200 OK` + danh sách 3 nhân viên

**4. Test Token sai/giả:**
```bash
curl -i http://localhost:8080/api/v1/employees \
  -H "Authorization: Bearer token_gia_mao_123"
```
→ Kỳ vọng vẫn `403 Forbidden` (vì `validateToken()` trả `false`, không set Authentication)

---

# Bổ sung: JwtAuthenticationEntryPoint — trả JSON lỗi rõ ràng

## File mới / thay đổi

| File | Thay đổi |
|---|---|
| `security/JwtAuthenticationEntryPoint.java` **(mới)** | `implements AuthenticationEntryPoint`, dùng `ObjectMapper` ghi JSON, status 401 |
| `security/JwtAuthenticationFilter.java` | Bỏ gọi `validateToken()` (chỉ trả `true/false`), thay bằng bắt cụ thể `ExpiredJwtException`, `MalformedJwtException`, `SignatureException`... rồi lưu lý do vào `request.setAttribute("jwt_exception", ...)` |
| `config/SecurityConfig.java` | Đăng ký `.exceptionHandling(ex -> ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))` |

## Vì sao 2 class này luôn đi đôi với nhau?

`JwtAuthenticationFilter` chạy **trước**, nó chỉ có nhiệm vụ *phát hiện* lỗi và ghi lại lý do — nó **không tự trả response** (vì đang ở giữa filter chain, response chưa nên bị "chốt" ở đây). Khi request đi tiếp mà không có `Authentication` nào được set, `authorizeHttpRequests()` sẽ từ chối truy cập → Spring Security tự động gọi đến `JwtAuthenticationEntryPoint.commence()` — đây mới là nơi **thực sự ghi JSON response** trả về Client.

```
JwtAuthenticationFilter          JwtAuthenticationEntryPoint
   (phat hien loi,        --->     (doc lai ly do, ghi JSON
    ghi request attribute)          tra ve Client, status 401)
```

## `JwtAuthenticationEntryPoint.commence()`

```java
@Override
public void commence(HttpServletRequest request, HttpServletResponse response,
                      AuthenticationException authException) throws IOException {

    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401

    String reason = (String) request.getAttribute("jwt_exception");

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("status", 401);
    body.put("error", "Unauthorized");
    body.put("message", "Unauthorized: Token khong hop le hoac da het han");
    if (reason != null) body.put("reason", reason);
    body.put("path", request.getRequestURI());

    objectMapper.writeValue(response.getOutputStream(), body);
}
```

## ⚠️ Thay đổi hành vi: quay lại `401` (không còn `403` như bài trước)

Bài `JwtAuthenticationFilter` trước đó, request không có Token trả về `403` (vì Spring Security dùng cơ chế mặc định khi chưa cấu hình entry point nào). Từ bài này, vì đã **khai báo tường minh** `JwtAuthenticationEntryPoint`, mọi trường hợp chưa xác thực đều đi qua đúng class này và trả về **`401`** — đúng chuẩn REST (`401` = chưa đăng nhập / token sai, `403` = đã đăng nhập nhưng không đủ quyền).

## Test 3 case

**1. Không gửi Token:**
```bash
curl -i http://localhost:8080/api/v1/employees
```
```json
{"status":401,"error":"Unauthorized","message":"Unauthorized: Token khong hop le hoac da het han","path":"/api/v1/employees"}
```
(không có field `reason` vì không có gì để phân tích)

**2. Token sai định dạng / bị chỉnh sửa:**
```bash
curl -i http://localhost:8080/api/v1/employees \
  -H "Authorization: Bearer token_gia_mao_123"
```
```json
{"status":401,"error":"Unauthorized","message":"Unauthorized: Token khong hop le hoac da het han","reason":"Invalid token format","path":"/api/v1/employees"}
```

**3. Token hết hạn** (để test nhanh, tạm sửa `app.jwt.expiration-ms=1000` trong `application.properties`, đăng nhập lấy token, đợi 2 giây, gọi lại):
```json
{"status":401,"error":"Unauthorized","message":"Unauthorized: Token khong hop le hoac da het han","reason":"Token expired","path":"/api/v1/employees"}
```

(nhớ đổi `expiration-ms` về lại `86400000` sau khi test xong)
