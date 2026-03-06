# Complete API Testing Guide with Token Authentication

All requests go through **API Gateway at port 8072**

## Step 1: Register Users

### Register Regular User
```bash
curl -X POST http://localhost:8072/auth-service/api/v1/register ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"john\",\"password\":\"pass123\",\"role\":\"ROLE_USER\"}"
```

### Register Admin User
```bash
curl -X POST http://localhost:8072/auth-service/api/v1/register ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"admin\",\"password\":\"admin123\",\"role\":\"ROLE_ADMIN\"}"
```

---

## Step 2: Login and Get Tokens

### Login as Regular User
```bash
curl -X POST http://localhost:8072/auth-service/api/v1/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"john\",\"password\":\"pass123\"}"
```

**Response:**
```json
{
  "token": "am9objpST0xFX1VTRVI=",
  "username": "john",
  "role": "ROLE_USER"
}
```

**Save the token value!** Use it in subsequent requests as: `Authorization: Bearer am9objpST0xFX1VTRVI=`

### Login as Admin
```bash
curl -X POST http://localhost:8072/auth-service/api/v1/login ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
```

**Response:**
```json
{
  "token": "YWRtaW46Uk9MRV9BRE1JTg==",
  "username": "admin",
  "role": "ROLE_ADMIN"
}
```

---

## Step 3: Admin Operations (Requires ADMIN Token)

### Add Bus Route
```bash
curl -X POST http://localhost:8072/admin-service/api/v1/addRoute ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg==" ^
  -d "{\"busnumber\":\"101\",\"source\":\"London\",\"destination\":\"Manchester\",\"price\":\"25\"}"
```

**Note:** After adding a route, you must manually add inventory for that bus.

### Add Inventory for Bus Route
```bash
curl -X POST http://localhost:8072/inventory-service/api/v1/addInventory ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg==" ^
  -d "{\"busnumber\":\"101\",\"availableseats\":\"40\"}"
```

### Edit Route
```bash
curl -X PUT http://localhost:8072/admin-service/api/v1/editRoute ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg==" ^
  -d "{\"busnumber\":\"101\",\"source\":\"London\",\"destination\":\"Birmingham\",\"price\":\"30\"}"
```

### Delete Route
```bash
curl -X DELETE http://localhost:8072/admin-service/api/v1/deleteRoute/101 ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg=="
```

---

## Step 4: Public Operations (No Auth Required)

### Fetch All Routes
```bash
curl http://localhost:8072/admin-service/api/v1/fetchAllRoutes
```

### Fetch Specific Route
```bash
curl http://localhost:8072/admin-service/api/v1/fetchRoute/101
```

### Check Seat Inventory
```bash
curl http://localhost:8072/inventory-service/api/v1/fetchInventory/101
```

### Admin Inventory Operations (Requires ADMIN Token)

**Edit Inventory** (Update available seats):
```bash
curl -X PUT http://localhost:8072/inventory-service/api/v1/editInventory ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg==" ^
  -d "{\"busnumber\":\"101\",\"availableseats\":\"35\"}"
```

**Delete Inventory**:
```bash
curl -X DELETE http://localhost:8072/inventory-service/api/v1/deleteInventory/101 ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg=="
```

---

## Step 5: User Operations (Requires USER Token)

### Create Booking
```bash
curl -X POST http://localhost:8072/booking-service/api/v1/createBooking ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer am9objpST0xFX1VTRVI=" ^
  -d "{\"busnumber\":\"101\",\"numberofseats\":\"2\"}"
```

**Note:** The `customerusername` is automatically extracted from the token!

**Response:**
```
Ticket Booked for user: john. Booking ID: <BOOKING_ID>
```

### Fetch My Bookings
```bash
curl http://localhost:8072/booking-service/api/v1/fetchMyBookings ^
  -H "Authorization: Bearer am9objpST0xFX1VTRVI="
```

### Fetch Specific Booking
```bash
curl http://localhost:8072/booking-service/api/v1/fetchBooking/<BOOKING_ID> ^
  -H "Authorization: Bearer am9objpST0xFX1VTRVI="
```

### Cancel Booking
```bash
curl -X POST http://localhost:8072/booking-service/api/v1/cancelBooking/<BOOKING_ID> ^
  -H "Authorization: Bearer am9objpST0xFX1VTRVI="
```

---

## Step 6: Admin Booking Operations (Requires ADMIN Token)

### Fetch All Bookings
```bash
curl http://localhost:8072/booking-service/api/v1/fetchAllBookings ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg=="
```

### Edit Booking
```bash
curl -X PUT http://localhost:8072/booking-service/api/v1/editBooking ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg==" ^
  -d "{\"bookingnumber\":\"<BOOKING_ID>\",\"status\":\"Confirmed\"}"
```

### Delete Booking
```bash
curl -X DELETE http://localhost:8072/booking-service/api/v1/deleteBooking/<BOOKING_ID> ^
  -H "Authorization: Bearer YWRtaW46Uk9MRV9BRE1JTg=="
```

---

## Complete Test Flow Example

```bash
# 1. Register users
curl -X POST http://localhost:8072/auth-service/api/v1/register -H "Content-Type: application/json" -d "{\"username\":\"john\",\"password\":\"pass123\",\"role\":\"ROLE_USER\"}"
curl -X POST http://localhost:8072/auth-service/api/v1/register -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"admin123\",\"role\":\"ROLE_ADMIN\"}"

# 2. Login and save tokens
curl -X POST http://localhost:8072/auth-service/api/v1/login -H "Content-Type: application/json" -d "{\"username\":\"john\",\"password\":\"pass123\"}"
# Save USER_TOKEN from response

curl -X POST http://localhost:8072/auth-service/api/v1/login -H "Content-Type: application/json" -d "{\"username\":\"admin\",\"password\":\"admin123\"}"
# Save ADMIN_TOKEN from response

# 3. Admin adds route
curl -X POST http://localhost:8072/admin-service/api/v1/addRoute -H "Content-Type: application/json" -H "Authorization: Bearer <ADMIN_TOKEN>" -d "{\"busnumber\":\"101\",\"source\":\"London\",\"destination\":\"Manchester\",\"price\":\"25\"}"

# 3b. Add inventory for the route (required before booking)
curl -X POST http://localhost:8072/inventory-service/api/v1/addInventory -H "Content-Type: application/json" -H "Authorization: Bearer <ADMIN_TOKEN>" -d "{\"busnumber\":\"101\",\"availableseats\":\"40\"}"

# 4. Check inventory (public)
curl http://localhost:8072/inventory-service/api/v1/fetchInventory/101

# 5. User creates booking
curl -X POST http://localhost:8072/booking-service/api/v1/createBooking -H "Content-Type: application/json" -H "Authorization: Bearer <USER_TOKEN>" -d "{\"busnumber\":\"101\",\"numberofseats\":\"2\"}"

# 6. User checks their bookings
curl http://localhost:8072/booking-service/api/v1/fetchMyBookings -H "Authorization: Bearer <USER_TOKEN>"

# 7. Check updated inventory
curl http://localhost:8072/inventory-service/api/v1/fetchInventory/101
```

---

## Token Format

Tokens are Base64 encoded strings containing `username:role`:
- User token example: `am9objpST0xFX1VTRVI=` (decodes to `john:ROLE_USER`)
- Admin token example: `YWRtaW46Uk9MRV9BRE1JTg==` (decodes to `admin:ROLE_ADMIN`)

---

## Security Features

✅ **Token-based authentication** - All protected endpoints require Bearer token  
✅ **Role-based access control** - Admin vs User permissions  
✅ **Ownership validation** - Users can only access their own bookings  
✅ **Automatic username extraction** - Username derived from token, not user input  

---

## Service URLs

- **Eureka Dashboard**: http://localhost:8070
- **ActiveMQ Console**: http://localhost:8161/admin (admin/admin)
- **API Gateway**: http://localhost:8072
- **Direct Service Ports**: Auth(8088), Booking(8084), Inventory(8085), Admin(8086), Payment(8087)
