# RE12345_TranThiKhanhHuyen_Hackathon_AI_DE_003

> Báo cáo & Lịch sử Prompt cho bài Hackathon AI — nền tảng **Rikkei Cinema**.

---

## Cấu trúc Repository

```
RE12345_TranThiKhanhHuyen_Hackathon_AI_DE_003
├── src
│   ├── refactoring     # Code TicketingService đã tái cấu trúc (Phần 1)
│   └── security        # JwtAuthenticationFilter + JsonAuthEntryPoint (Phần 2)
├── docs
│   └── erd_diagram.png # Hình ảnh ERD (Phần 3)
├── README.md           # [File này] Báo cáo & Lịch sử Prompt
└── .gitignore          # *.class, .idea/, target/, *.iml
```

---

## PHẦN 1: Tái cấu trúc hệ thống để dễ mở rộng

### Mục tiêu kỹ thuật
Hàm `bookTicket` cũ trộn 3 trách nhiệm: tính giá ghế, áp khuyến mãi, tích điểm + thông báo. Mỗi dịp lễ Tết phải sửa code → vi phạm **Open/Closed Principle**.

Giải pháp:
- **Strategy Pattern** cho giá ghế (`SeatPricingStrategy`) và khuyến mãi (`DiscountStrategy`).
- **Null Object** (`NoDiscount`) để loại bỏ rải rác `if (code == null)`.
- **Observer/Listener** (`BookingListener`) cho tích điểm và push notification.
- Hàm cốt lõi chỉ còn **điều phối**, không chứa `if/else` nghiệp vụ.

> Thêm loại ghế mới / khuyến mãi mới / cơ chế thông báo mới = **thêm 1 class và đăng ký**, KHÔNG sửa `bookTicket`.

### 1.1 Chiến lược tính giá ghế

```java
// SeatPricingStrategy.java
public interface SeatPricingStrategy {
    boolean supports(String seatType);
    double priceFor(ShowTime show);
}

// StandardSeatPricing.java
public class StandardSeatPricing implements SeatPricingStrategy {
    public boolean supports(String type) { return "STANDARD".equalsIgnoreCase(type); }
    public double priceFor(ShowTime show) { return show.getBasePrice(); }
}

// VipSeatPricing.java
public class VipSeatPricing implements SeatPricingStrategy {
    public boolean supports(String type) { return "VIP".equalsIgnoreCase(type); }
    public double priceFor(ShowTime show) { return show.getBasePrice() + 20_000; }
}

// SweetboxSeatPricing.java
public class SweetboxSeatPricing implements SeatPricingStrategy {
    public boolean supports(String type) { return "SWEETBOX".equalsIgnoreCase(type); }
    public double priceFor(ShowTime show) { return show.getBasePrice() + 50_000; }
}
```

```java
// SeatPriceCalculator.java
import java.util.List;

public class SeatPriceCalculator {
    private final List<SeatPricingStrategy> strategies;
    private final SeatPricingStrategy fallback = new StandardSeatPricing();

    public SeatPriceCalculator(List<SeatPricingStrategy> strategies) {
        this.strategies = strategies;
    }

    public double total(ShowTime show, List<Seat> seats) {
        double sum = 0;
        for (Seat seat : seats) {
            SeatPricingStrategy s = strategies.stream()
                    .filter(st -> st.supports(seat.getType()))
                    .findFirst()
                    .orElse(fallback);
            sum += s.priceFor(show);
        }
        return sum;
    }
}
```

### 1.2 Chiến lược khuyến mãi

```java
// DiscountStrategy.java
public interface DiscountStrategy {
    boolean appliesTo(String code);
    double apply(double total);
}

// StudentDiscount.java
public class StudentDiscount implements DiscountStrategy {
    public boolean appliesTo(String code) { return "STUDENT".equals(code); }
    public double apply(double total) { return total * 0.9; }
}

// FestivalDiscount.java
public class FestivalDiscount implements DiscountStrategy {
    public boolean appliesTo(String code) { return "FESTIVAL".equals(code); }
    public double apply(double total) { return Math.max(0, total - 40_000); } // chặn giá trị âm
}

// NoDiscount.java  (Null Object)
public class NoDiscount implements DiscountStrategy {
    public boolean appliesTo(String code) { return true; }
    public double apply(double total) { return total; }
}
```

```java
// DiscountResolver.java
import java.util.List;

public class DiscountResolver {
    private final List<DiscountStrategy> strategies;
    public DiscountResolver(List<DiscountStrategy> strategies) { this.strategies = strategies; }

    public double apply(double total, String code) {
        if (code == null) return total;
        return strategies.stream()
                .filter(d -> d.appliesTo(code))
                .findFirst()
                .orElse(new NoDiscount())
                .apply(total);
    }
}
```

### 1.3 Phản ứng sau khi đặt vé (Observer)

```java
// BookingListener.java
public interface BookingListener {
    void onBooked(Ticket ticket);
}

// LoyaltyPointsListener.java
public class LoyaltyPointsListener implements BookingListener {
    public void onBooked(Ticket ticket) {
        int points = (int) (ticket.getTotal() / 10_000);
        ticket.getUser().addPoints(points);
    }
}

// PushNotificationListener.java
public class PushNotificationListener implements BookingListener {
    public void onBooked(Ticket ticket) {
        System.out.println("Push notification to user device: Ticket booked!");
    }
}
```

### 1.4 Hàm cốt lõi sau khi tái cấu trúc

```java
// TicketingService.java
import java.util.List;

public class TicketingService {
    private final SeatPriceCalculator priceCalculator;
    private final DiscountResolver discountResolver;
    private final List<BookingListener> listeners;

    public TicketingService(SeatPriceCalculator priceCalculator,
                            DiscountResolver discountResolver,
                            List<BookingListener> listeners) {
        this.priceCalculator = priceCalculator;
        this.discountResolver = discountResolver;
        this.listeners = listeners;
    }

    public Ticket bookTicket(User user, ShowTime show, List<Seat> seats, String discountCode) {
        double subtotal = priceCalculator.total(show, seats);
        double total = discountResolver.apply(subtotal, discountCode);

        Ticket ticket = new Ticket(user, show, seats, total);
        listeners.forEach(l -> l.onBooked(ticket));
        return ticket;
    }
}
```

---

## PHẦN 2: Debugging bảo mật & xử lý lỗi hệ thống

### Nguyên nhân gốc rễ
`Jwts.parser().parseClaimsJws()` ném `SignatureException` khi token sai chữ ký. Filter **không bắt** exception này nên nó propagate qua filter chain. Vì lỗi xảy ra ở **tầng Servlet Filter — trước khi request tới `DispatcherServlet`**, nên `@ControllerAdvice` / `@ExceptionHandler` của Spring MVC **không bắt được** → container trả về **HTTP 500** thay vì 401.

### Tại sao KHÔNG nên chỉ dùng try-catch trong Filter
1. **Trùng lặp & dễ sót:** mỗi filter / mỗi loại exception lại phải tự nhớ xử lý.
2. **Không đồng nhất:** filter nằm ngoài tầm `@ControllerAdvice`, nhưng format JSON lỗi cần thống nhất toàn ứng dụng → cần một điểm tập trung.
3. **Spring Security đã có cơ chế chuẩn:** `AuthenticationEntryPoint` (lỗi xác thực) và `AccessDeniedHandler` (lỗi phân quyền) — đây mới là "tầng cao nhất" đúng nghĩa cho lỗi auth.

### 2.1 Filter — bắt lỗi và ủy quyền xử lý

```java
package com.rikkei.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final String secretKey;

    public JwtAuthenticationFilter(String secretKey) {
        this.secretKey = secretKey;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String token = authHeader.substring(7);
            String username = Jwts.parser()
                    .setSigningKey(secretKey)
                    .parseClaimsJws(token)
                    .getBody()
                    .getSubject();

            if (username != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                // ... set Authentication vào SecurityContext
            }
            filterChain.doFilter(request, response);

        } catch (JwtException ex) {
            // KHÔNG tự render JSON ở đây — ủy quyền cho điểm xử lý tập trung
            SecurityContextHolder.clearContext();
            throw new BadCredentialsException("Invalid JWT", ex);
        }
    }
}
```

### 2.2 Điểm xử lý tập trung — AuthenticationEntryPoint

```java
package com.rikkei.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.Map;

@Component
public class JsonAuthEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401
        response.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(response.getOutputStream(), Map.of(
            "error", "UNAUTHORIZED",
            "message", "Token không hợp lệ hoặc đã hết hạn"
        ));
    }
}
```

### 2.3 Đăng ký trong SecurityConfig

```java
@Bean
public SecurityFilterChain filterChain(HttpSecurity http,
                                       JsonAuthEntryPoint entryPoint,
                                       JwtAuthenticationFilter jwtFilter) throws Exception {
    http.exceptionHandling(e -> e.authenticationEntryPoint(entryPoint))
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
}
```

### Kết quả
Mọi lỗi xác thực (sai chữ ký, hết hạn, malformed) đều quy về một chỗ và trả về:

```json
{ "error": "UNAUTHORIZED", "message": "Token không hợp lệ hoặc đã hết hạn" }
```

> **Lưu ý bảo mật bổ sung:** `SECRET_KEY` hardcode trong source là lỗ hổng — nên đưa vào biến môi trường / vault. `setSigningKey(String)` đã deprecated ở jjwt mới; nên dùng `Keys.hmacShaKeyFor(...)`.

---

## PHẦN 3: Phân tích & thiết kế hệ thống với AI

### Nhiệm vụ 1 — Prompt đề xuất Tech Stack

```
Bạn là một Solution Architect giàu kinh nghiệm. Tôi đang xây dựng nền tảng
"Rikkei Cinema" cho một chuỗi rạp chiếu phim với các nghiệp vụ:
- Quản lý 3 vai trò người dùng: Khách hàng, Nhân viên soát vé, Quản lý rạp.
- Định giá động theo định dạng phim (2D/3D/IMAX), phụ phí khung giờ vàng (19h-21h +15%),
  ưu đãi đồng giá thứ Ba (50.000đ cho vé 2D), combo đồ ăn giảm 10%.
- Đặt ghế REAL-TIME: khi 1 khách chọn ghế, tất cả khách khác phải thấy ngay
  trạng thái "Đang giữ" trên màn hình của họ.

Hãy đề xuất một bộ Tech Stack hoàn chỉnh (frontend, backend, database, cơ chế
real-time, hạ tầng triển khai). Với MỖI lựa chọn, nêu lý do thuyết phục dành cho
khách hàng (chi phí, khả năng mở rộng, độ tin cậy). Đặc biệt giải thích kỹ công nghệ
xử lý real-time cho việc giữ ghế và cách tránh race condition khi 2 khách bấm cùng 1 ghế.
Trình bày dưới dạng bảng kèm phần kết luận ngắn gọn.
```

**Tóm tắt giải pháp & nhận xét phản biện:** React/Next.js + Spring Boot + PostgreSQL + **WebSocket (STOMP)** hoặc **Redis Pub/Sub** cho real-time; Redis giữ ghế với TTL (seat-lock). Phản biện: WebSocket thuần đủ cho quy mô vừa, nhưng để chống race condition phải khóa ghế nguyên tử ở tầng Redis/DB (`SETNX` + TTL) — chỉ broadcast sự kiện mà không khóa thì 2 khách vẫn có thể cùng giữ 1 ghế.

### Nhiệm vụ 2 — Prompt phân tích thực thể

```
Dựa trên các nghiệp vụ của nền tảng "Rikkei Cinema" ở trên, hãy đóng vai
Database Designer và bóc tách nghiệp vụ để xác định:
1. Toàn bộ các Entity cốt lõi của database.
2. Với mỗi Entity, liệt kê các thuộc tính quan trọng (kèm kiểu dữ liệu) và khóa chính.
3. Chỉ rõ mối quan hệ giữa các Entity (1-1, 1-n, n-n) và bảng trung gian nếu có.
4. Đặc biệt làm rõ cách mô hình hóa: định giá động, trạng thái ghế (trống/đang giữ/đã đặt),
   combo đồ ăn, và vé (Ticket/Booking).
Trình bày dạng danh sách có cấu trúc rõ ràng.
```

**Danh sách Entities (đã chốt):** `User` (role: CUSTOMER/STAFF/MANAGER), `Cinema`, `Room`, `Seat`, `Movie`, `ShowTime`, `Booking`, `BookingSeat`, `Ticket`, `FoodCombo`, `BookingCombo`, `Payment`, `PricingRule`, `SeatHold` (giữ ghế real-time, có TTL).

### Nhiệm vụ 3 — Prompt vẽ ERD (Mermaid)

```
Dựa trên danh sách Entity đã chốt cho "Rikkei Cinema", hãy sinh ra mã ERD theo
cú pháp Mermaid (erDiagram). Yêu cầu:
- Thể hiện đầy đủ thuộc tính, khóa chính (PK), khóa ngoại (FK) cho mỗi entity.
- Thể hiện đúng quan hệ 1-n và n-n (qua bảng trung gian BookingSeat, BookingCombo).
- Chỉ trả về khối mã Mermaid để tôi render trực tiếp.
```

**Mã ERD (render rồi export ra `docs/erd_diagram.png`):**

```mermaid
erDiagram
    USER ||--o{ BOOKING : makes
    CINEMA ||--o{ ROOM : has
    ROOM ||--o{ SEAT : contains
    ROOM ||--o{ SHOWTIME : hosts
    MOVIE ||--o{ SHOWTIME : scheduled_in
    SHOWTIME ||--o{ BOOKING : for
    BOOKING ||--|{ BOOKING_SEAT : includes
    SEAT ||--o{ BOOKING_SEAT : reserved_as
    BOOKING ||--o{ BOOKING_COMBO : adds
    FOOD_COMBO ||--o{ BOOKING_COMBO : in
    BOOKING ||--|| TICKET : issues
    BOOKING ||--|| PAYMENT : paid_by
    SHOWTIME ||--o{ SEAT_HOLD : locks
    SEAT ||--o{ SEAT_HOLD : held_as

    USER {
        long id PK
        string fullName
        string email
        string role
    }
    CINEMA {
        long id PK
        string name
        string address
    }
    ROOM {
        long id PK
        long cinemaId FK
        string name
    }
    SEAT {
        long id PK
        long roomId FK
        string type
        string code
    }
    MOVIE {
        long id PK
        string title
        string format
    }
    SHOWTIME {
        long id PK
        long roomId FK
        long movieId FK
        datetime startTime
        double basePrice
    }
    BOOKING {
        long id PK
        long userId FK
        long showtimeId FK
        double total
        string status
    }
    BOOKING_SEAT {
        long bookingId FK
        long seatId FK
        double price
    }
    FOOD_COMBO {
        long id PK
        string name
        double price
    }
    BOOKING_COMBO {
        long bookingId FK
        long comboId FK
        int quantity
    }
    TICKET {
        long id PK
        long bookingId FK
        string qrCode
    }
    PAYMENT {
        long id PK
        long bookingId FK
        double amount
        string method
    }
    SEAT_HOLD {
        long id PK
        long seatId FK
        long showtimeId FK
        long userId FK
        datetime expiresAt
    }
```

---

## BÁO CÁO BẮT BUỘC

### 1. Mục tiêu kỹ thuật
- **Phần 1:** Strategy Pattern (giá ghế + khuyến mãi), Null Object, Observer (tích điểm/thông báo) để đạt Open/Closed Principle.
- **Phần 2:** Xử lý exception xác thực tập trung qua `AuthenticationEntryPoint` thay vì try-catch rải rác trong filter.
- **Phần 3:** WebSocket/Redis cho real-time, mô hình hóa entity và ERD chuẩn hóa.

### 2. Lịch sử Prompt (Prompt Chain)
> Đề bài cấm dùng 1 prompt duy nhất cho mỗi bài.

**Phần 1 — Refactoring:**
1. "Phân tích các vi phạm SOLID trong hàm `bookTicket` dưới đây và liệt kê từng trách nhiệm đang bị trộn lẫn."
2. "Tách logic tính giá ghế ra khỏi hàm bằng Strategy Pattern; viết interface `SeatPricingStrategy` và các class cho STANDARD/VIP/SWEETBOX."
3. "Tiếp tục tách phần khuyến mãi thành `DiscountStrategy`; dùng Null Object để loại bỏ `if (code == null)`."
4. "Tách tích điểm + push notification bằng Observer (`BookingListener`); viết lại `bookTicket` chỉ còn điều phối."

**Phần 2 — Security debugging:**
1. "Phân tích log `SignatureException` này: tại sao server trả 500 thay vì 401? Lỗi xảy ra ở tầng nào trong Spring Security?"
2. "Tại sao `@ControllerAdvice` không bắt được exception phát sinh trong Servlet Filter?"
3. "Đề xuất cách bắt lỗi tập trung trả JSON đồng nhất qua `AuthenticationEntryPoint`; viết code filter + entry point + config."

**Phần 3 — System design:**
1. Prompt Tech Stack (xem Nhiệm vụ 1).
2. Prompt Entity Analysis (xem Nhiệm vụ 2).
3. Prompt vẽ ERD Mermaid (xem Nhiệm vụ 3).

### 3. Phân tích lỗi AI (ít nhất 1 điểm AI làm sai/chưa tối ưu lần đầu)
- **Phần 1:** Lần sinh đầu, AI để `FestivalDiscount` trả `total - 40000` mà **không chặn giá trị âm** (đơn hàng nhỏ hơn 40k sẽ ra tổng âm). → Khắc phục: bọc `Math.max(0, total - 40_000)`.
- **Phần 2:** Lần đầu AI chỉ gợi ý try-catch bên trong filter. → Phản biện: filter nằm ngoài tầm `@ControllerAdvice` và làm format lỗi không đồng nhất. → Khắc phục: chuyển sang `AuthenticationEntryPoint` để xử lý tập trung.
