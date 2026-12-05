package com.dangvietanh.cast;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UpdateHistoryStore {

    public static final class HistoryEntry {
        public final long versionCode;
        public final String versionName;
        public final String date;
        public final String title;
        public final List<String> changes;

        public HistoryEntry(long versionCode, String versionName, String date, String title, List<String> changes) {
            this.versionCode = versionCode;
            this.versionName = versionName;
            this.date = date;
            this.title = title;
            this.changes = changes;
        }
    }

    private UpdateHistoryStore() {
    }

    public static void saveServerPayload(Context context, String rawJson) {
        if (context == null || rawJson == null || rawJson.trim().isEmpty()) return;
        try {
            JSONObject obj = new JSONObject(rawJson);
            if (obj.has("history") || obj.has("versionCode")) {
                Prefs.setCachedUpdateHistoryJson(context, rawJson);
            }
        } catch (Exception ignored) {
        }
    }

    public static List<HistoryEntry> getHistory(Context context) {
        Map<Long, HistoryEntry> byVersion = new LinkedHashMap<>();

        // 1. Built-in history always available offline
        for (HistoryEntry entry : getBuiltInEntries()) {
            byVersion.put(entry.versionCode, entry);
        }

        // 2. Merge cached server history (newer versions or updated notes override built-in)
        if (context != null) {
            String cached = Prefs.getCachedUpdateHistoryJson(context);
            if (cached != null && !cached.trim().isEmpty()) {
                for (HistoryEntry entry : parseServerJson(cached)) {
                    byVersion.put(entry.versionCode, entry);
                }
            }
        }

        List<HistoryEntry> list = new ArrayList<>(byVersion.values());
        Collections.sort(list, new Comparator<HistoryEntry>() {
            @Override
            public int compare(HistoryEntry a, HistoryEntry b) {
                return Long.compare(b.versionCode, a.versionCode);
            }
        });
        return list;
    }

    public static String getCurrentReleaseDate(Context context, long localVersionCode) {
        for (HistoryEntry entry : getHistory(context)) {
            if (entry.versionCode == localVersionCode && entry.date != null && !entry.date.isEmpty()) {
                return entry.date;
            }
        }
        return "05/12/2026";
    }

    private static List<HistoryEntry> parseServerJson(String rawJson) {
        List<HistoryEntry> result = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(rawJson);
            JSONArray arr = root.optJSONArray("history");
            if (arr != null && arr.length() > 0) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item == null) continue;
                    long code = item.optLong("versionCode", 0);
                    String name = item.optString("versionName", code > 0 ? String.valueOf(code) : "");
                    String date = item.optString("date", "");
                    String title = item.optString("title", "Cập nhật phiên bản v" + name);
                    List<String> changes = new ArrayList<>();
                    JSONArray chArr = item.optJSONArray("changes");
                    if (chArr != null) {
                        for (int j = 0; j < chArr.length(); j++) {
                            String line = chArr.optString(j, "").trim();
                            if (!line.isEmpty()) changes.add(line);
                        }
                    }
                    if (code > 0) {
                        result.add(new HistoryEntry(code, name, date, title, changes));
                    }
                }
            } else if (root.has("versionCode")) {
                long code = root.optLong("versionCode", 0);
                String name = root.optString("versionName", String.valueOf(code));
                String date = root.optString("releaseDate", "");
                String note = root.optString("changelog", "");
                List<String> changes = new ArrayList<>();
                if (!note.isEmpty()) changes.add(note);
                if (code > 0) {
                    result.add(new HistoryEntry(code, name, date, "Phiên bản v" + name, changes));
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private static List<HistoryEntry> getBuiltInEntries() {
        List<HistoryEntry> list = new ArrayList<>();

        List<String> v30 = new ArrayList<>();
        v30.add("Nâng cấp cơ chế tính tốc độ đọc Thuyết minh thông minh theo 5 mức nhịp (1.0x đến 1.85x) bám sát thời lượng hiển thị phụ đề thực tế, giữ nguyên chất giọng tự nhiên không méo tiếng");
        v30.add("Tự động làm sạch ký tự thừa trong lời thoại trước khi đọc và cân chỉnh lại tốc độ ngay khi phát giúp câu thoại dài hay đối thoại nhanh luôn khớp nhịp phim");
        v30.add("Hiển thị rõ tiến độ số tập hiện có (xx/xx Tập) cùng trạng thái Sắp công chiếu và Dừng công chiếu với màu nhãn phân biệt trên Trang chủ, Khám phá, Tìm kiếm, Danh sách, Thông tin phim và Trình phát");
        v30.add("Bổ sung hộp thoại thông báo trực quan khi chọn xem phim Sắp công chiếu hoặc Đã dừng công chiếu giúp trải nghiệm chọn phim mạch lạc hơn");
        list.add(new HistoryEntry(30L, "4.7.5", "05/12/2026", "Tối Ưu Tốc Độ Đọc Thuyết Minh & Hiển Thị Tiến Độ Tập Phim", v30));

        List<String> v29 = new ArrayList<>();
        v29.add("Khắc phục triệt để tình trạng viền sáng khi chọn bị cắt lẹm ở mép nút trên thanh điều hướng, trang Danh sách, Khám phá và các bảng tùy chọn trình phát");
        v29.add("Thay thế toàn bộ mũi tên và biểu tượng điều hướng bằng đồ họa sắc nét, căn giữa chuẩn xác ở thanh điều khiển trình phát và màn hình Trang chủ");
        v29.add("Căn thẳng hàng đồng bộ cột biểu tượng trên thanh điều hướng bên trái giúp giao diện gọn gàng và cân đối hơn");
        list.add(new HistoryEntry(29L, "4.7.4", "01/12/2026", "Hoàn Thiện Viền Chọn Trọn Vẹn & Căn Chuẩn Biểu Tượng Toàn Ứng Dụng", v29));

        List<String> v28 = new ArrayList<>();
        v28.add("Tối ưu hiệu năng hiển thị trên máy chiếu và TV cấu hình nhẹ: chỉ tải hình ảnh các mục đang hiện trên màn hình và giải phóng ảnh khi cuộn qua");
        v28.add("Khắc phục triệt để lỗi danh sách phim và các bảng tùy chọn trình phát bị cuộn đè lên thanh lọc hoặc tiêu đề bảng");
        v28.add("Thiết kế lại bộ lọc trang Khám phá gọn gàng, rõ nhãn và ưu tiên hiển thị phim năm mới nhất trên toàn bộ hệ thống");
        list.add(new HistoryEntry(28L, "4.7.3", "30/11/2026", "Tối Ưu Tải Ảnh Theo Màn Hình, Sửa Lỗi Đè Bảng & Ưu Tiên Phim Mới Nhất", v28));

        List<String> v27 = new ArrayList<>();
        v27.add("Khắc phục triệt để lỗi bo tròn góc nút bấm và thẻ hiển thị bị gãy nhọn hai đầu trên một số dòng máy chiếu và TV Android");
        v27.add("Đồng bộ lại độ cong bo góc tự động theo kích thước thực tế của từng nút và khung kính mờ trên toàn bộ ứng dụng");
        list.add(new HistoryEntry(27L, "4.7.2", "30/11/2026", "Sửa Lỗi Gãy Bo Góc Nút Bấm Trên Máy Chiếu & TV Android", v27));

        List<String> v26 = new ArrayList<>();
        v26.add("Không lưu phiên đăng nhập trên thiết bị: mỗi lần mở lại ứng dụng sẽ tự động quay về màn hình đăng nhập để quét mã QR hoặc nhập mã thiết bị 9 số mới");
        v26.add("Tự động đăng xuất và xóa thông tin tài khoản ngay khi thoát hoặc rời khỏi ứng dụng, bảo vệ quyền riêng tư tối đa trên TV và máy chiếu dùng chung");
        list.add(new HistoryEntry(26L, "4.7.1", "29/11/2026", "Tăng Cường Bảo Mật Phiên Đăng Nhập Theo Từng Lượt Sử Dụng", v26));

        List<String> v25 = new ArrayList<>();
        v25.add("Nâng cấp cơ chế Giọng thuyết minh đọc tức thì theo phụ đề, loại bỏ hoàn toàn độ trễ khi bắt đầu câu thoại bằng cách nạp sẵn câu kế tiếp vào trình phát dự phòng");
        v25.add("Tự động nạp trước các lời thuyết minh sắp tới về bộ nhớ thiết bị TV và làm ấm sẵn dữ liệu âm thanh trên máy chủ giúp phát mượt mà ngay khi mở tập hoặc tua nhanh");
        list.add(new HistoryEntry(25L, "4.7.0", "27/11/2026", "Thuyết Minh Tức Thì Không Độ Trễ & Làm Ấm Bộ Nhớ Đệm Thông Minh", v25));

        List<String> v24 = new ArrayList<>();
        v24.add("Khắc phục triệt để tình trạng thanh điều khiển trình phát và các bảng tùy chọn không hiện viền sáng báo vị trí chọn khi dùng điều khiển từ xa");
        v24.add("Tự động giữ vững và khôi phục vị trí đang chọn khi ẩn hiện thanh điều khiển phát phim, chuyển phần/tập, làm mới danh sách hoặc đóng mở các bảng cài đặt");
        v24.add("Cô lập điều hướng chính xác theo từng màn hình và tối ưu khả năng nhận phím điều hướng trên mọi dòng Android TV, TV Box và Máy chiếu");
        list.add(new HistoryEntry(24L, "4.6.9", "26/11/2026", "Khắc Phục Triệt Để Lỗi Mất Vị Trí Chọn Điều Khiển Từ Xa Toàn Ứng Dụng", v24));

        List<String> v23 = new ArrayList<>();
        v23.add("Cải tiến tính năng Thuyết minh đọc trọn vẹn hết câu, không bị ngắt quãng giữa chừng khi qua khoảng lặng giữa hai câu phụ đề");
        v23.add("Tự động căn chỉnh tốc độ đọc khớp nhịp hiển thị phụ đề và tốc độ phát phim, tránh đọc quá gấp ở các câu phụ đề ngắn");
        v23.add("Giữ chất giọng trong trẻo tự nhiên, hạn chế tối đa tình trạng méo tiếng khi cần tăng tốc độ đọc");
        list.add(new HistoryEntry(23L, "4.6.8", "26/11/2026", "Nâng Cấp Thuyết Minh Đọc Trọn Câu, Khớp Nhịp & Giữ Giọng Tự Nhiên", v23));

        List<String> v22 = new ArrayList<>();
        v22.add("Nâng cấp hiệu ứng khung tải toàn màn hình mượt mà cho trang Thông tin phim đồng bộ phong cách với Trang chủ");
        list.add(new HistoryEntry(22L, "4.6.7", "26/11/2026", "Khung Tải Mượt Mà Toàn Màn Hình Cho Trang Thông Tin Phim", v22));

        List<String> v21 = new ArrayList<>();
        v21.add("Nâng cấp chế độ Độ sáng & Chi tiết (Máy chiếu) với 4 mức Mặc định, Sáng nhẹ, Sáng rõ và Siêu sáng giúp hình ảnh rõ nét vùng tối và nổi bật chi tiết nhân vật khi chiếu trên máy chiếu");
        v21.add("Chuẩn hóa bộ cài đặt mặc định tối ưu cho TV: tự động chọn máy chủ tối ưu, cỡ phụ đề 18, vị trí 8%, giọng thuyết minh Hoài My, tự chuyển tập, tải trước tập kế, hiệu ứng chuyển cảnh, tự bỏ qua giới thiệu và giữ thuyết minh khi chuyển tập");
        v21.add("Sắp xếp danh sách tập phim trong trình phát tăng dần từ Tập 01 đến tập cuối, hiển thị đầy đủ ảnh thu nhỏ rõ nét và tự động trỏ vào tập đang phát");
        list.add(new HistoryEntry(21L, "4.6.6", "26/11/2026", "Chế Độ Sáng Rõ Cho Máy Chiếu, Mặc Định Tối Ưu & Danh Sách Tập Từ Tập 01", v21));

        List<String> v20 = new ArrayList<>();
        v20.add("Hiển thị chính xác tên máy chủ đang phát trên góc trên trái trình phát và nổi bật nhãn Đang phát trong bảng Chọn máy chủ");
        v20.add("Tự động trỏ sẵn điều khiển vào đúng máy chủ đang phát khi mở bảng Chọn máy chủ phát");
        list.add(new HistoryEntry(20L, "4.6.5", "26/11/2026", "Hiển Thị Rõ Máy Chủ Đang Phát Trong Trình Phát Phim", v20));

        List<String> v19 = new ArrayList<>();
        v19.add("Khắc phục triệt để lỗi ảnh áp phích dọc bị kéo giãn ngang và cắt mất hai bên khi mới tải trên Trang chủ, Thông tin phim và Trình phát");
        v19.add("Chuẩn hóa tỉ lệ khung thẻ phim dọc đúng chuẩn 2:3 sắc nét và mượt mà trên mọi dòng Android TV và máy chiếu");
        list.add(new HistoryEntry(19L, "4.6.4", "26/11/2026", "Sửa Triệt Để Lỗi Méo Ảnh Áp Phích Dọc & Chuẩn Hóa Khung Thẻ 2:3", v19));

        List<String> v18 = new ArrayList<>();
        v18.add("Nâng cấp màn hình chờ tải Trang chủ bằng hiệu ứng khung tải mượt mà và chỉnh nền khung khởi động tối trong suốt hài hòa hơn");
        v18.add("Chuẩn hóa hiển thị ảnh áp phích dọc và hình nền ngang sắc nét, đầy khung trên Trang chủ, Thông tin phim và bảng Thông tin bộ phim trong trình phát");
        v18.add("Tự động ẩn nút Danh sách tập khi đang xem Phim lẻ giúp điều hướng remote gọn gàng hơn");
        v18.add("Bảo vệ và tự động khôi phục chính xác vị trí đang xem trước đó, bổ sung nút tua nhanh về mốc cũ nếu luồng phát khởi động lại từ đầu");
        v18.add("Khắc phục sự cố thoát ứng dụng khi nhấn Tìm kiếm và sửa lỗi khung viền trắng bị phóng to tràn màn hình ở trang Tìm kiếm");
        list.add(new HistoryEntry(18L, "4.6.3", "26/11/2026", "Khung Tải Trang Chủ Mới, Bảo Vệ Vị Trí Đang Xem & Sửa Lỗi Tìm Kiếm", v18));

        List<String> v17 = new ArrayList<>();
        v17.add("Khắc phục lỗi hiện bảng đếm ngược Tập tiếp theo quá sớm khi chưa tới đoạn kết thúc phim");
        v17.add("Hoàn thiện nút Bỏ qua giới thiệu, dấu mốc mở đầu/kết thúc trên thanh tua, ghi chú trạng thái và thông báo khi xem hết tập cuối");
        v17.add("Thu gọn danh sách tập phim ở trang Thông tin phim thành 1 hàng ngang cuộn mượt từ Tập 01 đến tập cuối, tự cuộn tới tập đang xem");
        v17.add("Khắc phục lỗi khung ảnh bìa đứng bị trống trên trang Thông tin phim và đồng bộ viền trắng khi chọn thẻ tập");
        list.add(new HistoryEntry(17L, "4.6.2", "26/11/2026", "Chuẩn Hóa Chuyển Tập, Bỏ Qua Giới Thiệu & Danh Sách Tập 1 Hàng Ngang", v17));

        List<String> v16 = new ArrayList<>();
        v16.add("Khắc phục sự cố thoát ứng dụng khi mở trang Thông tin phim trên một số dòng Android TV và máy chiếu");
        v16.add("Tối ưu độ ổn định khi hiển thị và cuộn danh sách tập phim cùng thao tác điều khiển từ xa trên màn hình Chi tiết phim");
        list.add(new HistoryEntry(16L, "4.6.1", "26/11/2026", "Bản Vá Ổn Định Màn Hình Thông Tin Phim & Danh Sách Tập", v16));

        List<String> v15 = new ArrayList<>();
        v15.add("Nâng cấp thanh menu bên trái thiết kế vuông góc gọn gàng, tự động thu gọn chỉ hiện biểu tượng khi xem danh sách phim và mở rộng đầy đủ khi di chuyển sang thanh menu ở cả Trang chủ lẫn Thông tin phim");
        v15.add("Thay hiệu ứng chọn bằng viền trắng sắc nét kết hợp phóng to nhẹ nhàng, chuẩn hóa hiển thị áp phích dọc và hình nền ngang rõ nét trên toàn bộ ứng dụng");
        v15.add("Khắc phục lỗi cuộn ngược lên đầu Trang chủ và tối ưu điều khiển bằng remote TV lên cụm nút góc trên phải cùng danh sách tập phim sắp xếp từ Tập 1 gọn gàng");
        v15.add("Thiết kế lại bảng Tùy chỉnh phụ đề & thuyết minh (giữ nguyên vị trí chọn khi bấm tăng giảm), bảng Cài đặt trình phát gọn gàng, thay khung tải bằng vòng xoay ngay nút Phát/Tạm dừng và tối ưu tốc độ chuyển máy chủ phát phim");
        list.add(new HistoryEntry(15L, "4.6", "26/11/2026", "Tối Ưu Điều Khiển Remote TV, Thanh Menu Tự Thu Gọn & Trình Phát Mượt Mà", v15));

        List<String> v14 = new ArrayList<>();
        v14.add("Đồng bộ toàn bộ nút bấm, biểu tượng, thanh menu và thẻ điều khiển sang phong cách kính mờ trong suốt bo tròn 40dp không viền kèm bóng đổ sâu sang trọng");
        v14.add("Tối ưu tự động độ trong suốt tương thích cả Android TV thế hệ mới lẫn các dòng Tivi, máy chiếu đời cũ giúp hiển thị sắc nét và dịu mắt");
        v14.add("Giữ nguyên hiệu ứng phóng to mượt mà và phát sáng khi chọn bằng điều khiển từ xa trên Trang chủ, Thông tin phim và Trình phát");
        list.add(new HistoryEntry(14L, "4.5", "24/11/2026", "Giao Diện Kính Mờ Trong Suốt 40dp Không Viền Toàn Hệ Thống", v14));

        List<String> v13 = new ArrayList<>();
        v13.add("Nâng cấp hiệu ứng chọn bằng remote TV: mục đang chọn tự động phóng to mượt mà, nổi khối 3D và phát sáng viền hồng rực rỡ trên mọi dòng tivi");
        v13.add("Tối ưu điều hướng 4 hướng liền mạch xuyên suốt từ thanh menu trái, thanh công cụ góc trên đến từng thẻ phim ở Trang chủ");
        v13.add("Hoàn thiện điều hướng từ xa cho màn hình Thông tin phim và thanh điều khiển Trình phát giúp di chuyển chính xác qua mọi nút bấm, thanh tua và thẻ tập tiếp theo");
        list.add(new HistoryEntry(13L, "4.4", "24/11/2026", "Tối Ưu Điều Khiển Remote TV & Hiệu Ứng Phóng To Phát Sáng Rực Rỡ", v13));

        List<String> v12 = new ArrayList<>();
        v12.add("Thiết kế lại toàn bộ thanh điều khiển trình phát tối giản tinh tế với thanh thời gian mảnh không viền, không che phụ đề");
        v12.add("Nhóm biểu tượng Máy chủ, Thuyết minh, Phụ đề, Thông tin và Tải lại gọn gàng trên góc phải kèm thanh tiện ích dọc chuyển nhanh Độ tương phản, Tự chuyển tập và Tràn viền");
        v12.add("Bổ sung nút Tạm dừng/Phát dạng kính mờ cân đối, tua nhanh 10 giây sắc nét và thẻ thông báo nổi phía trên cùng khi đổi chế độ");
        list.add(new HistoryEntry(12L, "4.3", "24/11/2026", "Giao Diện Trình Phát Tối Giản Tinh Tế & Điều Khiển Nhanh Thông Minh", v12));

        List<String> v11 = new ArrayList<>();
        v11.add("Thiết kế lại toàn bộ màn hình Chi tiết phim với hình nền tràn viền sắc nét, áp phích nổi bật và thanh điều hướng biểu tượng tinh gọn bên trái");
        v11.add("Hiển thị đầy đủ tên tiếng Việt, tên gốc, điểm IMDb, thời lượng, năm phát hành, nhãn chất lượng, thẻ thể loại/quốc gia và cụm nút thao tác gọn gàng");
        v11.add("Nâng cấp danh sách tập phim dạng lưới ảnh thu nhỏ 5 cột 16:9 trực quan kèm hiệu ứng khung sáng hồng rực rỡ cho tập đang chọn");
        list.add(new HistoryEntry(11L, "4.2", "23/11/2026", "Thiết Kế Mới Màn Hình Chi Tiết Phim & Lưới Tập Ảnh Thu Nhỏ 5 Cột", v11));

        List<String> v10 = new ArrayList<>();
        v10.add("Thiết kế lại giao diện Trang chủ chuẩn Android TV với thanh menu cố định gọn gàng bên trái, không che khuất nội dung phim");
        v10.add("Hiển thị banner phim nổi bật toàn màn hình cùng thanh tiện ích Tìm kiếm, Danh sách, Cài đặt, Đồng hồ và Wi-Fi ở góc trên");
        v10.add("Tinh chỉnh hàng Tiếp tục xem và danh sách phim nhỏ gọn, sắc nét kèm biểu tượng phát nhanh và khung sáng rõ nét khi di chuyển bằng remote");
        v10.add("Nâng cấp bề mặt kính mờ tối dịu mắt, giảm độ bo góc và loại bỏ phần nền đục cồng kềnh trên toàn bộ các màn hình và bảng cài đặt");
        list.add(new HistoryEntry(10L, "4.1", "23/11/2026", "Tinh Gọn Giao Diện Trang Chủ & Nâng Cấp Trải Nghiệm Android TV Chuẩn Rạp Phim", v10));

        List<String> v9 = new ArrayList<>();
        v9.add("Giao diện rạp phim màn hình ngang thế hệ mới dành riêng cho Android TV và Máy chiếu với hiệu ứng kính mờ không viền sang trọng");
        v9.add("Đăng nhập nhanh chóng qua mã QR hoặc mã thiết bị 9 số trực tiếp trên màn hình TV");
        v9.add("Kho phim trang chủ, tìm kiếm, khám phá theo thể loại/quốc gia, tủ phim cá nhân và trang chi tiết phim đầy đủ thông tin, diễn viên, phim liên quan");
        v9.add("Trình phát phim siêu mượt hỗ trợ chọn máy chủ phát, danh sách tập, tự động chuyển tập mượt mà, tràn viền màn hình, phụ đề song ngữ, dịch tự động và thuyết minh thông minh");
        v9.add("Giữ nguyên quy trình kiểm tra và tự động cập nhật phiên bản mới qua mạng Wi-Fi cho mọi dòng thiết bị");
        list.add(new HistoryEntry(9L, "4.0", "23/11/2026", "Giao Diện Rạp Phim Toàn Diện Thế Hệ Mới Cho Android TV & Máy Chiếu", v9));

        List<String> v8 = new ArrayList<>();
        v8.add("Tối ưu tốc độ ghép nối mã QR giữa điện thoại, máy tính và màn hình TV / máy chiếu");
        v8.add("Hỗ trợ kết nối tương thích liền mạch cho cả các thiết bị TV đang dùng phiên bản trước");
        v8.add("Cải thiện tốc độ kiểm tra và tự động tải bản cập nhật ứng dụng mới qua mạng Wi-Fi");
        v8.add("Đồng bộ thông tin phiên bản với trang Tải Ứng Dụng dành cho thành viên trên dangvietanh.com");
        list.add(new HistoryEntry(8L, "3.5", "19/11/2026", "Tăng Tốc Kết Nối Mã QR & Nâng Cấp Tự Động Cập Nhật Trên TV", v8));

        List<String> v7 = new ArrayList<>();
        v7.add("Bổ sung bảng Tùy chỉnh phụ đề đầy đủ: Phông chữ, Màu sắc, Cỡ chữ, Vị trí, Viền chữ, Độ trễ, Dịch tự động 108 ngôn ngữ và Thuyết minh thông minh");
        v7.add("Nâng cấp hiển thị phụ đề song ngữ Việt - Anh sắc nét: hỗ trợ đảo vị trí 2 dòng, thanh phân cách và tự ngắt dòng cân đối dễ đọc từ xa");
        v7.add("Đồng bộ cài đặt phụ đề tức thì hai chiều giữa điện thoại điều khiển và màn hình TV");
        v7.add("Hỗ trợ dùng phím điều hướng và nút Quay lại trên remote TV để đóng mở nhanh bảng tùy chỉnh phụ đề");
        list.add(new HistoryEntry(7L, "3.4", "17/11/2026", "Tùy Chỉnh Phụ Đề Toàn Diện, Phụ Đề Song Ngữ & Thuyết Minh Đa Ngôn Ngữ", v7));

        List<String> v6 = new ArrayList<>();
        v6.add("Làm phẳng các thẻ chức năng bên trong bảng Cài đặt giúp giao diện thanh thoát và hiện đại hơn");
        v6.add("Loại bỏ khung viền màu cam mặc định khi di chuyển chọn mục bằng remote trên máy chiếu và TV");
        v6.add("Nâng cấp hiệu ứng sáng nổi bật cho nút đang được chọn trên màn hình trình chiếu");
        v6.add("Căn chỉnh lại khoảng cách giữa biểu trưng và tên ứng dụng cân đối trên mọi dòng TV và máy chiếu");
        list.add(new HistoryEntry(6L, "3.3", "16/11/2026", "Tối Ưu Giao Diện Cài Đặt & Điều Khiển Bằng Remote Trên Máy Chiếu", v6));

        List<String> v5 = new ArrayList<>();
        v5.add("Nâng cấp trình phát phim 4K 60fps HDR cho hình ảnh sắc nét và chuyển động mượt mà trên màn hình lớn");
        v5.add("Tự động nhận biết sự cố luồng phát và hiển thị bảng thông báo hướng dẫn rõ ràng trên màn hình");
        v5.add("Tối ưu hiệu năng hiển thị trong lúc đang phát phim giúp thiết bị hoạt động mát và ổn định hơn");
        v5.add("Ẩn các nút không cần thiết trên màn hình TV và thu gọn nút Ngắt kết nối thành biểu tượng tinh tế");
        v5.add("Bổ sung hiệu ứng chuyển cảnh êm ái từ màn hình chờ quét mã QR sang màn hình chiếu phim");
        v5.add("Thiết kế lại nút Quay lại và nút Đóng trong bảng Cài đặt theo phong cách biểu tượng tối giản");
        list.add(new HistoryEntry(5L, "3.2", "16/11/2026", "Phát Phim 4K HDR 60fps Siêu Mượt & Tối Ưu Hiệu Năng TV", v5));

        List<String> v4 = new ArrayList<>();
        v4.add("Làm mượt hiệu ứng vòng xoay kết nối trên màn hình khởi động ứng dụng");
        v4.add("Tối giản giao diện màn hình chờ khi sử dụng trực tiếp trên ứng dụng TV");
        v4.add("Hiển thị ảnh áp phích của bộ phim đang xem trong lúc nạp dữ liệu phát");
        v4.add("Chuẩn hóa tên gọi mục Cài đặt và câu từ thân thiện với trải nghiệm xem phim gia đình");
        v4.add("Đồng bộ hiệu ứng nền kính mờ trong suốt sang trọng trên toàn bộ các bảng điều khiển");
        v4.add("Bổ sung mục xem thông tin các tính năng mới ngay trong phần Cài đặt của TV");
        list.add(new HistoryEntry(4L, "3.1", "15/11/2026", "Nâng Cấp Giao Diện Rạp Phim & Bảng Cài Đặt Kính Mờ", v4));

        List<String> v3 = new ArrayList<>();
        v3.add("Thiết kế lại giao diện điều khiển khi xem phim với thanh thông tin phía trên, cụm nút nhanh bên trái và thanh thời gian phía dưới");
        v3.add("Mở rộng khung hiển thị trạng thái kết nối rõ ràng hơn trên màn hình khởi động");
        v3.add("Kết nối nút Cài đặt ngay trên màn hình phát phim để mở nhanh bảng tùy chỉnh bằng remote TV");
        list.add(new HistoryEntry(3L, "3.0", "15/11/2026", "Giao Diện Điều Khiển Trình Phát Mới & Menu Cài Đặt Nhanh", v3));

        List<String> v2 = new ArrayList<>();
        v2.add("Bổ sung màn hình khởi động rạp phim cùng bảng điều khiển và dọn bộ nhớ đệm tiện lợi");
        v2.add("Hỗ trợ tùy chọn tự động mở ứng dụng khi bật TV hoặc máy chiếu và tối ưu âm thanh");
        v2.add("Tích hợp tính năng tự động kiểm tra và cập nhật phiên bản mới trực tiếp qua mạng Wi-Fi");
        list.add(new HistoryEntry(2L, "2.0", "14/11/2026", "Màn Hình Khởi Động Mới & Tự Động Cập Nhật Qua Wi-Fi", v2));

        List<String> v1 = new ArrayList<>();
        v1.add("Ra mắt ứng dụng trình chiếu phim màn hình lớn dành riêng cho Android TV, Google TV và Máy chiếu");
        v1.add("Hỗ trợ kết nối nhanh bằng mã QR hoặc mã 6 ký tự, đồng bộ phát phim và phụ đề theo thời gian thực");
        list.add(new HistoryEntry(1L, "1.0", "10/11/2026", "Phiên Bản Chính Thức Đầu Tiên Cho Android TV & Máy Chiếu", v1));

        return list;
    }
}
