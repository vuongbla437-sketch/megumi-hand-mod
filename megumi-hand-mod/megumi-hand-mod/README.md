# Bàn Tay Megumi (Megumi's Hand) — Mod Forge 1.20.1

Vật phẩm **Bàn Tay Megumi** cho phép bạn dùng bộ chiêu kiểu Ten Shadows (lấy cảm hứng từ moveset Megumi trong Jujutsu Shenanigans).

## Cách dùng trong game

| Thao tác | Tác dụng |
|---|---|
| Chuột phải | Dùng chiêu đang chọn |
| Shift + chuột phải | Đổi sang chiêu tiếp theo (tên chiêu hiện trên thanh action bar) |

Lấy vật phẩm: tab sáng tạo **Bàn Tay Megumi**, hoặc `/give @s megumihand:megumi_hand`, hoặc craft:

```
Xương   Túi mực    Xương
Túi mực Mắt Ender  Túi mực
Xương   Túi mực    Xương
```

## Danh sách chiêu

| # | Chiêu | Hiệu ứng | Hồi chiêu |
|---|---|---|---|
| 1 | Divine Dogs | Gọi 2 sói (vòng cổ đen/trắng) chiến đấu 20 giây, tự nhắm mục tiêu đang ngắm | 20s |
| 2 | Nue Flight | Lao vút theo hướng nhìn ~1.5 giây, rơi chậm, giật điện kẻ địch lướt qua | 12s |
| 3 | Toad | Lưỡi cóc kéo mục tiêu đang ngắm về phía bạn, gây 4 sát thương + làm chậm | 8s |
| 4 | Max Elephant | Khối bóng khổng lồ giáng xuống chỗ đang ngắm: 14 sát thương, hất tung, làm chậm | 18s |
| 5 | Rabbit Escape | Bầy thỏ bung ra từ bóng, sát thương diện rộng; bạn tàng hình + chạy nhanh 5s | 14s |
| 6 | Well's Unknown Abyss | Cóc cánh nhấc mục tiêu lên cao rồi đập xuống (14 sát thương) | 22s |
| 7 | Lurking Shadow | Ẩn vào bóng: tàng hình, tốc độ III, giáp 7s | 10s |
| 8 | Mahoraga | Triệu hồi golem 160 máu trong 45s, **thích nghi** với từng loại sát thương (mỗi lần trúng cùng loại, nhận ít hơn 30%, tối đa 90%). Tốn 3 tim máu của bạn (Creative miễn phí) | 100s |
| 9 | Domain: Chimera Shadow Garden | Lãnh địa bán kính 14 block trong 15s: kẻ địch bị chậm, yếu, tối mắt, mất máu dần; bạn mạnh hơn và **hồi chiêu các chiêu khác nhanh hơn 60%** | 150s |

Mỗi chiêu có hồi chiêu riêng (lưu trong vật phẩm). Chiêu cần mục tiêu (Toad, Well's Unknown Abyss) sẽ không tốn hồi chiêu nếu không ngắm trúng ai.

## Build

Cần **JDK 17**.

```
./gradlew build          # Windows: gradlew.bat build
```

File mod nằm ở `build/libs/megumihand-1.0.0.jar` → bỏ vào thư mục `mods` của Minecraft Java 1.20.1 có **Forge 47.3.0 trở lên**.

Chạy thử ngay trong môi trường dev: `./gradlew runClient`.
Mở bằng IntelliJ/Eclipse: import thư mục này như một project Gradle.

## Cấu trúc code

- `ModItems` – đăng ký vật phẩm + tab sáng tạo
- `MegumiHandItem` – chuột phải / shift + chuột phải, hồi chiêu, tooltip
- `Move` – danh sách chiêu và thời gian hồi
- `Moves` – cài đặt từng chiêu
- `Scheduler` – bộ hẹn giờ phía server (chiêu "vài tick sau", tự biến mất)
- `ShikigamiEvents` – tick scheduler, thích nghi của Mahoraga, xóa thức thần còn sót khi load lại world

## Tuỳ chỉnh

- Chỉnh sát thương / thời gian / hồi chiêu: `Move.java` (hồi chiêu) và `Moves.java` (phần còn lại).
- Thức thần hiện đang dùng mob vanilla (sói, vex, ếch, thỏ, iron golem) + hạt hiệu ứng nên không cần model riêng. Muốn model/texture riêng thì thay bằng entity tùy chỉnh (ví dụ dùng GeckoLib).
- Icon vật phẩm: `src/main/resources/assets/megumihand/textures/item/megumi_hand.png` (16x16, có thể thay bằng ảnh của bạn).
