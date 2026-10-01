i created Oauth2 fail handler and success handler
# LoginByGoogleOAuth
for success handler 
when user login success,
querry email in database and if user exist
set cookie and redirect to home page
if not take name and email from google and save in database
and set cookie and redirect to home page
for fail handler 404 page login fail
cookie that you set is refresh token before set hashing to save on the database and set cookie for browser
create token you can use jwt to create token i already wrote
require flow :
FE click Login Google
↓
/oauth2/authorization/google
↓
Google
↓
OAuth2SuccessHandler
↓
Find/Create User
↓
Generate REFRESH TOKEN
↓
Hash refresh token → DB
Raw refresh token → HttpOnly Cookie
↓
Redirect → localhost:5173
↓
FE Home/App load
↓
POST /api/v1/auth/refresh
↓
Browser tự gửi refresh-token cookie
↓
BE validate refresh token
↓
Generate ACCESS TOKEN
↓
Response
{
"accessToken": "eyJ..."
}
↓
FE giữ access token trong memory
↓
Call API:
Authorization: Bearer eyJ...
and the fe here i will test my seld on postman or browser u don need to write for fe
