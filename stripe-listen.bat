@echo off
REM Chạy lúc dev local: forward webhook Stripe (amount_capturable_updated/succeeded/payment_failed/canceled)
REM về đúng endpoint backend. Phải để cửa sổ này chạy song song lúc test thanh toán,
REM đóng lại là webhook ngừng tới ngay. Đọc STRIPE_SECRET_KEY từ .env (không hardcode).
setlocal enabledelayedexpansion

for /f "tokens=1,* delims==" %%a in ('findstr /b "STRIPE_SECRET_KEY=" .env') do set STRIPE_SECRET_KEY=%%b

if "%STRIPE_SECRET_KEY%"=="" (
    echo Khong tim thay STRIPE_SECRET_KEY trong .env
    exit /b 1
)

stripe listen ^
  --api-key %STRIPE_SECRET_KEY% ^
  --events payment_intent.amount_capturable_updated,payment_intent.succeeded,payment_intent.payment_failed,payment_intent.canceled ^
  --forward-to http://localhost:8080/api/v1/payment/stripe/webhook
