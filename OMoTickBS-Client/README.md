
# OMoTickBS-Client

## 🚀 Hướng dẫn chạy dự án frontend (React + Vite)

### 1. Yêu cầu môi trường
- Node.js 18+
- npm

### 2. Các bước setup nhanh
1. **Clone source:**
	```bash
	git clone https://github.com/N4Marco/OMoTickBS.git
	cd OMoTickBS/OMoTickBS-Client
	```
2. **Cài dependencies:**
	```bash
	npm install
	```
3. **Cấu hình endpoint backend nếu cần:**
	- Mặc định FE gọi BE tại `http://localhost:8080/api/v1` (xem file `src/lib/axios.ts`)
	- Nếu backend chạy port khác, sửa lại baseURL cho đúng.
4. **Chạy FE:**
	```bash
	npm run dev
	```
5. **Truy cập:**
	- http://localhost:5173 (mặc định Vite)
