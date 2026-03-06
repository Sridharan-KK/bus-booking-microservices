# Bus Booking Microservices System - Use Case Documentation

## System Overview

A complete microservices-based bus ticket booking platform with secure authentication, role-based access control, and event-driven architecture using choreography saga pattern.

---

## Architecture Components

### Microservices (8 Services)
1. **Eureka Server** (8070) - Service discovery and registry
2. **Config Server** (8071) - Centralized configuration management
3. **API Gateway** (8072) - Single entry point for all client requests
4. **Auth Service** (8088) - User authentication and authorization
5. **Admin Service** (8086) - Bus route management
6. **Booking Service** (8084) - Ticket booking and management
7. **Inventory Service** (8085) - Seat availability tracking
8. **Payment Service** (8087) - Payment processing

### Infrastructure
- **PostgreSQL** (2022) - Relational database
- **ActiveMQ** (61616, 8161) - Message broker for async communication

---

## Use Cases

### Use Case 1: User Registration and Authentication

**Actors:** Customer, Admin

**Flow:**
1. User registers with username, password, and role (ROLE_USER or ROLE_ADMIN)
2. System stores encrypted credentials in database
3. User logs in with credentials
4. System validates and returns JWT-like token containing username and role
5. User includes token in subsequent API requests

**API Endpoints:**
```bash
POST /auth-service/api/v1/register
POST /auth-service/api/v1/login
```

**Security:** Passwords encrypted using BCrypt, tokens are Base64-encoded username:role pairs

---

### Use Case 2: Admin Manages Bus Routes

**Actors:** Admin

**Preconditions:** Admin must be authenticated with ROLE_ADMIN

**Flow:**
1. Admin logs in and receives admin token
2. Admin adds new bus route with bus number, source, destination, and price
3. System creates route in database
4. **Admin must manually add inventory** for the bus route with initial seat count (e.g., 40 seats)
5. System stores inventory record
6. Admin can edit or delete existing routes
7. Public users can view all available routes

**API Endpoints:**
```bash
POST /admin-service/api/v1/addRoute (Admin only)
PUT /admin-service/api/v1/editRoute (Admin only)
DELETE /admin-service/api/v1/deleteRoute/{busNumber} (Admin only)
GET /admin-service/api/v1/fetchAllRoutes (Public)
GET /admin-service/api/v1/fetchRoute/{busNumber} (Public)

# Inventory Management
POST /inventory-service/api/v1/addInventory (Public - should be admin only)
PUT /inventory-service/api/v1/editInventory (Public - should be admin only)
DELETE /inventory-service/api/v1/deleteInventory/{busNumber} (Public - should be admin only)
```

**Business Rules:**
- Only admins can create, edit, or delete routes
- After creating a route, inventory must be added separately
- Default seat count is typically 40 seats per bus
- Public users can browse routes without authentication

---

### Use Case 3: Customer Books Bus Ticket

**Actors:** Customer

**Preconditions:** 
- Customer must be authenticated with ROLE_USER
- Bus route must exist
- Sufficient seats must be available

**Flow:**
1. Customer browses available routes (public endpoint)
2. Customer checks seat availability for desired bus
3. Customer creates booking with bus number and number of seats
4. System validates seat availability
5. System creates booking with "Pending" status
6. **Choreography Saga Pattern:**
   - Booking service sends message to `busservice` queue
   - Payment service consumes message, creates payment record
   - Payment service sends message to `payment-service-queue`
   - Inventory service consumes message, reduces available seats
   - Inventory service sends message to `inventory-service-queue`
   - Booking service consumes message, updates status to "Confirmed"
   - Booking service creates passenger records
7. Customer receives booking confirmation with booking ID

**API Endpoints:**
```bash
GET /admin-service/api/v1/fetchAllRoutes (Public)
GET /inventory-service/api/v1/fetchInventory/{busNumber} (Public)
POST /booking-service/api/v1/createBooking (User only)
GET /booking-service/api/v1/fetchMyBookings (User only)
GET /booking-service/api/v1/fetchBooking/{bookingId} (User/Admin)
```

**Business Rules:**
- Username automatically extracted from token (prevents impersonation)
- Booking fails if insufficient seats available
- Saga pattern ensures data consistency across services
- Users can only view their own bookings

**Message Queues:**
- `busservice` - Booking → Payment
- `payment-service-queue` - Payment → Inventory
- `inventory-service-queue` - Inventory → Booking

---

### Use Case 4: Customer Cancels Booking

**Actors:** Customer

**Preconditions:**
- Customer must be authenticated
- Booking must exist and belong to customer
- Booking status must be "Confirmed"

**Flow:**
1. Customer requests cancellation with booking ID
2. System verifies booking ownership
3. System updates booking status to "Cancelled"
4. System sends message to `booking-cancellation-queue`
5. Inventory service consumes message and restores seats
6. Customer receives cancellation confirmation

**API Endpoints:**
```bash
POST /booking-service/api/v1/cancelBooking/{bookingId} (User only)
```

**Business Rules:**
- Users can only cancel their own bookings
- Only confirmed bookings can be cancelled
- Seat inventory automatically restored upon cancellation

---

### Use Case 5: Admin Views All Bookings

**Actors:** Admin

**Preconditions:** Admin must be authenticated with ROLE_ADMIN

**Flow:**
1. Admin logs in with admin credentials
2. Admin requests all bookings across all customers
3. System validates admin role
4. System returns complete booking list with customer details

**API Endpoints:**
```bash
GET /booking-service/api/v1/fetchAllBookings (Admin only)
PUT /booking-service/api/v1/editBooking (Admin only)
DELETE /booking-service/api/v1/deleteBooking/{bookingId} (Admin only)
```

**Business Rules:**
- Only admins can view all bookings
- Admins can edit or delete any booking
- Regular users cannot access other users' bookings

---

## Security Model

### Authentication
- **Token-based authentication** using Base64-encoded tokens
- Token format: `username:role` (e.g., `john:ROLE_USER`)
- Tokens passed via `Authorization: Bearer <token>` header

### Authorization (RBAC)
- **ROLE_USER**: Can create bookings, view own bookings, cancel own bookings
- **ROLE_ADMIN**: Can manage routes, view all bookings, edit/delete any booking

### Access Control Matrix

| Endpoint | Public | User | Admin |
|----------|--------|------|-------|
| Register/Login | ✅ | ✅ | ✅ |
| View Routes | ✅ | ✅ | ✅ |
| Check Inventory | ✅ | ✅ | ✅ |
| Add/Edit/Delete Route | ❌ | ❌ | ✅ |
| Create Booking | ❌ | ✅ | ✅ |
| View Own Bookings | ❌ | ✅ | ✅ |
| View All Bookings | ❌ | ❌ | ✅ |
| Cancel Own Booking | ❌ | ✅ | ✅ |
| Edit/Delete Any Booking | ❌ | ❌ | ✅ |

---

## Data Flow - Complete Booking Journey

```
1. Customer → API Gateway → Booking Service
   ↓
2. Booking Service creates booking (status: Pending)
   ↓
3. Booking Service → ActiveMQ (busservice queue)
   ↓
4. Payment Service ← ActiveMQ
   ↓
5. Payment Service creates payment record
   ↓
6. Payment Service → ActiveMQ (payment-service-queue)
   ↓
7. Inventory Service ← ActiveMQ
   ↓
8. Inventory Service reduces available seats
   ↓
9. Inventory Service → ActiveMQ (inventory-service-queue)
   ↓
10. Booking Service ← ActiveMQ
    ↓
11. Booking Service updates status to "Confirmed"
    ↓
12. Booking Service creates passenger records
    ↓
13. Customer receives confirmation
```

---

## Key Features

✅ **Microservices Architecture** - Independent, scalable services  
✅ **Service Discovery** - Eureka for dynamic service registration  
✅ **API Gateway** - Single entry point with routing  
✅ **Token Authentication** - Secure JWT-like tokens  
✅ **Role-Based Access Control** - User and Admin roles  
✅ **Event-Driven Architecture** - Choreography saga pattern  
✅ **Message Queues** - ActiveMQ for async communication  
✅ **Data Consistency** - Saga pattern ensures eventual consistency  
✅ **Ownership Validation** - Users can only access their own data  
✅ **Automatic Rollback** - Cancellation restores inventory  

---

## Testing the System

### Quick Start
```bash
# 1. Start all services
docker-compose -f docker-compose-optimized.yml up -d

# 2. Verify services at Eureka Dashboard
http://localhost:8070

# 3. Register users
curl -X POST http://localhost:8072/auth-service/api/v1/register \
  -H "Content-Type: application/json" \
  -d '{"username":"john","password":"pass123","role":"ROLE_USER"}'

curl -X POST http://localhost:8072/auth-service/api/v1/register \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123","role":"ROLE_ADMIN"}'

# 4. Login and get tokens
curl -X POST http://localhost:8072/auth-service/api/v1/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# 5. Add route (use admin token from step 4)
curl -X POST http://localhost:8072/admin-service/api/v1/addRoute \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_TOKEN>" \
  -d '{"busnumber":"101","source":"London","destination":"Manchester","price":"25"}'

# 6. Add inventory for the route
curl -X POST http://localhost:8072/inventory-service/api/v1/addInventory \
  -H "Content-Type: application/json" \
  -d '{"busnumber":"101","availableseats":"40"}'

# 7. Create booking (use user token)
curl -X POST http://localhost:8072/booking-service/api/v1/createBooking \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <USER_TOKEN>" \
  -d '{"busnumber":"101","numberofseats":"2"}'
```

---

## Monitoring and Management

- **Eureka Dashboard**: http://localhost:8070 - View registered services
- **ActiveMQ Console**: http://localhost:8161/admin (admin/admin) - Monitor message queues
- **API Gateway**: http://localhost:8072 - All API requests

---

## Technology Stack

- **Framework**: Spring Boot 3.2.5, Spring Cloud 2023.0.1
- **Service Discovery**: Netflix Eureka
- **API Gateway**: Spring Cloud Gateway
- **Security**: Spring Security with BCrypt
- **Messaging**: ActiveMQ 5.14.3
- **Database**: PostgreSQL
- **ORM**: Spring Data JPA / Hibernate
- **Build**: Maven
- **Containerization**: Docker, Docker Compose
- **Java Version**: 21

---

## Project Structure

```
Microservices project/
├── authservice/          # Authentication & authorization
├── adminservice/         # Route management
├── bookingservice/       # Booking operations
├── inventoryservice/     # Seat inventory
├── paymentservice/       # Payment processing
├── eurekaserver/         # Service registry
├── configserver/         # Configuration server
├── gatewaysever/         # API gateway
├── docker-compose-optimized.yml
└── API-TEST-GUIDE.md
```

---

## Conclusion

This microservices system demonstrates enterprise-grade architecture with:
- **Scalability**: Each service can scale independently
- **Resilience**: Service failures don't cascade
- **Security**: Token-based auth with RBAC
- **Consistency**: Saga pattern for distributed transactions
- **Maintainability**: Clear separation of concerns

For detailed API testing examples, see [API-TEST-GUIDE.md](API-TEST-GUIDE.md)
