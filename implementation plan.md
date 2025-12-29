# implementation plan
note dự án như sau:
Xây backend cho app (android/ios) tính lương, chấm công, quản lý nhân viên
Tech stack : 
Java Spring Boot
Phpmyadmin

trong app này bao gồm các chức sau
- sếp hoặc quản lý (hoặc bất cứ ai có chức vụ cao như trưởng phòng, quyền cao, admin) có thể:
    + tự custom ngày tính lương, ví dụ tính từ 30 tháng này đến 30 tháng sau, hoặc mùng 1 tháng này đến mùng 1 tháng sau...
    + tự cấu hình các rule để trừ tiền khi : đi muộn giờ, nghỉ làm nửa buổi , nghỉ làm nguyên ngày , nghỉ làm có phép và không phép, hoặc không trừ, …có thể cấu hình số tiền trừ theo từng mức.
    + duyệt đơn nghỉ của nhân viên, xem đơn nghỉ…
    + xem lương của toàn bộ thành viên trong nhóm/công ty/cơ quan mà mình quản lý
    + phân quyền các thành viên trong nhóm/công ty/cơ quan mà mình quản lý
    + thêm thành viên vào nhóm/công ty/cơ quan mà mình quản lý

- tất cả các user có thể:
    + đăng nhập
    + đăng ký
    + thay đổi mật khẩu
    + thay đổi thông tin cá nhân
    + tạo đơn nghỉ phép
    + xem đơn nghỉ phép của mình
    + xem thông tin cá nhân
    + xem thông tin nhóm
    + xem thông tin công ty
    + xem lương của mình, hiển thị tổng số lương theo tháng , theo giờ , theo phút
    + xem lịch sử chấm công của mình

* Lưu ý cốt lõi: Hệ thống thiết kế theo mô hình SaaS (Đa công ty).
    * Tất cả các query lấy dữ liệu (Group, Position, Employee...) BẮT BUỘC phải có điều kiện WHERE company_id = ... để tránh lộ dữ liệu giữa các công ty.



2. Logic Tính Toán Quan Trọng (Core Business Logic)
A. Logic Chấm công & Đi muộn (Attendance)
Khi User check-in/check-out, hệ thống cần tính toán ngay các chỉ số sau:
1. Xác định đi muộn (late_minutes):
    * Lấy work_start_time từ bảng Group.
    * Công thức: late_minutes = Check_in_Time - Group.work_start_time.
    * Lưu ý: Nếu kết quả < 0 (đi sớm) thì late_minutes = 0.
2. Xác định vắng mặt (Absent):
    * Chạy Cronjob (Tác vụ ngầm) vào cuối ngày (ví dụ 23:59).
    * Quét tất cả nhân viên. Kiểm tra work_days trong bảng Group xem hôm nay có phải ngày làm việc không (tránh trừ nhầm Chủ nhật).
    * Nếu là ngày làm việc mà không có record check_in -> Tạo bản ghi Attendance với status = 'ABSENT'.
B. Logic Trừ tiền tự động (Auto Deduction)
Khi tính lương hoặc chốt công, hệ thống quét bảng deduction_rule và deduction_tier theo logic:
1. Dựa vào cột type trong deduction_rule:
    * Nếu type == 'LATE': Lấy giá trị late_minutes trong bảng Attendance để so sánh.
    * Nếu type == 'ABSENT': Đếm tổng số ngày có status ABSENT để so sánh.
2. Quét Tier (Bậc thang):
Ví dụ đi muộn 15 phút. Hệ thống query bảng Tier: SQL SELECT amount FROM deduction_tier
WHERE rule_id = [ID_Luat_Di_Muon]
AND 15 >= min_value
AND 15 <= max_value
* 
* Cộng dồn số tiền này vào tổng phạt.
C. Logic Chu kỳ lương (Pay Cycle Options)
Khi bấm nút "Tính lương tháng X", hệ thống cần xác định ngày bắt đầu (startDate) và ngày kết thúc (endDate) dựa vào group.pay_cycle_mode:
* Mode 1 (1 - End):
    * startDate = Ngày 1 tháng X.
    * endDate = Ngày cuối cùng tháng X.
* Mode 2 (10 - 10):
    * startDate = Ngày 10 tháng trước.
    * endDate = Ngày 10 tháng này.
* Mode 3 (Custom):
    * Lấy start và end từ bảng Group.
    * startDate = Ngày [group.start] tháng trước.
    * endDate = Ngày [group.end] tháng này.



3. Công thức tính lương (Payroll Formula)
Khi chốt sổ (Tạo record trong bảng Payroll), áp dụng công thức:
* Bước 1: Xác định thu nhập cơ bản
    * Nếu is_daily_salary = true (Lương ngày): Gross_Income = (salary_basic * Số_ngày_đi_làm) + allowance
    * Nếu is_daily_salary = false (Lương tháng): Gross_Income = salary_basic + allowance (Lưu ý: Có thể chia nhỏ lương tháng theo ngày công chuẩn nếu công ty yêu cầu, nhưng tạm thời tính full).
* Bước 2: Tính tổng phạt (Total_Deduction)
    * Total_Deduction = Tổng tiền phạt từ các Rule (Đi muộn + Nghỉ không phép...).
* Bước 3: Lương thực lãnh (Final_Salary)
    * Final_Salary = Gross_Income - Total_Deduction.



4. Danh sách các API cần ưu tiên (Checklist)
1. Auth: Login, Register (Tạo Company + Owner Account).
2. Setup:
    * CRUD Group (Cài đặt giờ làm, chu kỳ lương).
    * CRUD Rule & Tier (Cài đặt luật phạt).
    * Add Member (Thêm nhân viên vào nhóm, set lương, phụ cấp).
3. Operation:
    * Check-in / Check-out (Mobile).
    * Get Monthly Attendance (Xem bảng công).
    * Calculate Payroll (API quan trọng nhất: Chạy tính toán và trả về bảng lương dự thảo).
    * Confirm Payroll (Chốt lương, đổi status sang PAID).



Lời nhắn cho Dev: "Anh xem kỹ cái cột type trong bảng Rule và 2 cột start/end trong bảng Group nhé. Logic tính toán động nằm hết ở đó."


DB đang ở host như sau:
name:
chamcong

pass:
bKdR2aUp4m1tEvYHi75e

username:
chamcong

https://172.104.39.234:8443/phpmyadmin/index.php

Host: 127.0.0.1
Port: 3306

Truy vấn tạo các bảng, các cột như sau:
// --- 1. CORE SYSTEM (Người dùng & Công ty) ---
Table account {
  id int [pk, increment]
  email varchar
  phone varchar
  password varchar
  full_name varchar
  avatar varchar
  bank_account varchar
  bank varchar
  status varchar // Active, Inactive
}

Table company {
  id int [pk, increment]
  name varchar
  owner_id int [ref: > account.id] // Người tạo công ty
}

// --- 2. STRUCTURE (Nhóm & Vai trò) ---
Table group {
  id int [pk, increment]
  company_id int [ref: > company.id] // Thuộc công ty nào
  owner_id int [ref: > account.id] // Trưởng nhóm
  group_name varchar
  
  // Cấu hình tính lương
  pay_cycle_mode int // 1: 1-End, 2: 10-10, 3: Custom
  date_start int // Ngày bắt đầu chu kỳ (VD: 15)
  date_end int // Ngày kết thúc chu kỳ (VD: 14)
  
  // Cấu hình ngày giờ làm việc (Mới thêm)
  work_days varchar // VD: "2,3,4,5,6" (Thứ 2 đến thứ 6)
  work_start_time time // VD: 08:00:00
  work_end_time time // VD: 17:30:00
}

Table role {
  id int [pk, increment]
  role_name varchar // Admin, Manager, Staff
  can_view_others_salary boolean
  can_edit_rules boolean
}

Table position {
  id int [pk, increment]
  company_id int [ref: > company.id] // Chức vụ thuộc công ty nào
  position_name varchar // CEO, Dev, Tester...
}

Table group_members {
  id int [pk, increment]
  group_id int [ref: > group.id]
  account_id int [ref: > account.id]
  role_id int [ref: > role.id]
  position_id int [ref: > position.id]
  
  // Thông tin lương nhân sự
  salary_basic decimal // Lương cơ bản
  allowance decimal // Phụ cấp (Ăn, xăng...)
  is_daily_salary boolean // True: Lương ngày, False: Lương tháng
}

// --- 3. RULES & PENALTY (Quy định phạt) ---
Table deduction_rule {
  id int [pk, increment]
  group_id int [ref: > group.id]
  rule_name varchar // VD: "Đi muộn", "Nghỉ không phép"
  type varchar // Quan trọng: LATE, ABSENT, NO_CHECKOUT...
}

Table deduction_tier {
  id int [pk, increment]
  rule_id int [ref: > deduction_rule.id]
  min_value int // VD: 1 (phút)
  max_value int // VD: 10 (phút)
  amount decimal // VD: 20000
}

// --- 4. OPERATION (Chấm công & Lương) ---
Table attendance {
  id int [pk, increment]
  account_id int [ref: > account.id]
  group_id int [ref: > group.id]
  work_date date
  check_in datetime
  check_out datetime
  late_minutes int // Tính toán dựa trên group.work_start_time
  status varchar // PRESENT, LATE, ABSENT...
}

Table payroll {
  id int [pk, increment]
  account_id int [ref: > account.id]
  group_id int [ref: > group.id]
  month int
  year int
  
  // Kết quả tính toán
  total_income decimal // Lương + Phụ cấp
  total_deduction decimal // Tổng tiền phạt
  final_salary decimal // Thực lãnh
  status varchar // Draft, Confirmed, Paid
}
