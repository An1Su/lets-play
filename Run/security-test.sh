#!/bin/bash

# Comprehensive Role-Based Security Test Script
echo "🔒 Testing Role-Based Security for Let's Play API..."
echo "=================================================="

API_BASE="https://localhost:8443/api"

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m'

# Test counters
PASS_COUNT=0
FAIL_COUNT=0

test_security() {
    local description="$1"
    local method="$2"
    local endpoint="$3"
    local data="$4"
    local token="$5"
    local expected_status="$6"

    echo -e "\n${BLUE}Testing:${NC} $description"

    local curl_cmd="curl -s -w '%{http_code}' -o /dev/null"

    if [ ! -z "$token" ]; then
        curl_cmd="$curl_cmd -H 'Authorization: Bearer $token'"
    fi

    if [ ! -z "$data" ]; then
        curl_cmd="$curl_cmd -H 'Content-Type: application/json' -d '$data'"
    fi

    curl_cmd="$curl_cmd -X $method $API_BASE$endpoint"

    local status_code=$(eval $curl_cmd)

    if [ "$status_code" = "$expected_status" ]; then
        echo -e "${GREEN}✅ PASS${NC} - Got expected $status_code"
        ((PASS_COUNT++))
    else
        echo -e "${RED}❌ FAIL${NC} - Expected $expected_status, got $status_code"
        ((FAIL_COUNT++))
    fi
}

# Wait for API to be ready
echo "Waiting for API to start..."
for i in {1..30}; do
    if curl -s $API_BASE/products > /dev/null 2>&1; then
        echo "✅ API is ready!"
        break
    fi
    sleep 2
    if [ $i -eq 30 ]; then
        echo "❌ API did not start in time"
        exit 1
    fi
done

# Setup test data
echo -e "\n${YELLOW}Setting up test users...${NC}"

# Register test users
curl -s -X POST $API_BASE/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","email":"user@test.com","password":"password123","role":"USER"}' > /dev/null

curl -s -X POST $API_BASE/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"username":"testadmin","email":"admin@test.com","password":"admin123","role":"ADMIN"}' > /dev/null

# Get tokens
USER_RESPONSE=$(curl -s -X POST $API_BASE/auth/signin \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123"}')
USER_TOKEN=$(echo $USER_RESPONSE | grep -o '"token":"[^"]*' | cut -d'"' -f4)

ADMIN_RESPONSE=$(curl -s -X POST $API_BASE/auth/signin \
  -H "Content-Type: application/json" \
  -d '{"username":"testadmin","password":"admin123"}')
ADMIN_TOKEN=$(echo $ADMIN_RESPONSE | grep -o '"token":"[^"]*' | cut -d'"' -f4)

echo "User token: ${USER_TOKEN:0:20}..."
echo "Admin token: ${ADMIN_TOKEN:0:20}..."

# Test data
PRODUCT_DATA='{"name":"Security Test Product","description":"Testing security","price":99.99,"quantity":10,"category":"Test"}'

echo -e "\n${YELLOW}🧪 Testing Product Endpoints Security...${NC}"

# Products - Public GET operations
test_security "GET /products (no auth - should work)" "GET" "/products" "" "" "200"
test_security "GET /products (user token - should work)" "GET" "/products" "" "$USER_TOKEN" "200"
test_security "GET /products (admin token - should work)" "GET" "/products" "" "$ADMIN_TOKEN" "200"

# Products - Admin-only POST operations  
test_security "POST /products (no auth - should fail)" "POST" "/products" "$PRODUCT_DATA" "" "403"
test_security "POST /products (user token - should fail)" "POST" "/products" "$PRODUCT_DATA" "$USER_TOKEN" "403"
test_security "POST /products (admin token - should work)" "POST" "/products" "$PRODUCT_DATA" "$ADMIN_TOKEN" "200"

# Products - Admin-only PUT operations
test_security "PUT /products/123 (no auth - should fail)" "PUT" "/products/123" "$PRODUCT_DATA" "" "403"
test_security "PUT /products/123 (user token - should fail)" "PUT" "/products/123" "$PRODUCT_DATA" "$USER_TOKEN" "403"
test_security "PUT /products/123 (admin token - should work/404)" "PUT" "/products/123" "$PRODUCT_DATA" "$ADMIN_TOKEN" "404"

# Products - Admin-only DELETE operations
test_security "DELETE /products/123 (no auth - should fail)" "DELETE" "/products/123" "" "" "403"
test_security "DELETE /products/123 (user token - should fail)" "DELETE" "/products/123" "" "$USER_TOKEN" "403"
test_security "DELETE /products/123 (admin token - should work/404)" "DELETE" "/products/123" "" "$ADMIN_TOKEN" "404"

echo -e "\n${YELLOW}👥 Testing User Endpoints Security...${NC}"

# Users - Admin-only operations
test_security "GET /users (no auth - should fail)" "GET" "/users" "" "" "403"
test_security "GET /users (user token - should fail)" "GET" "/users" "" "$USER_TOKEN" "403"
test_security "GET /users (admin token - should work)" "GET" "/users" "" "$ADMIN_TOKEN" "200"

test_security "POST /users (no auth - should fail)" "POST" "/users" '{"username":"newuser","email":"new@test.com","password":"password123","role":"USER"}' "" "403"
test_security "POST /users (user token - should fail)" "POST" "/users" '{"username":"newuser","email":"new@test.com","password":"password123","role":"USER"}' "$USER_TOKEN" "403"
test_security "POST /users (admin token - should work)" "POST" "/users" '{"username":"newuser","email":"new@test.com","password":"password123","role":"USER"}' "$ADMIN_TOKEN" "200"

echo -e "\n${YELLOW}🔐 Testing Authentication Endpoints...${NC}"

# Auth endpoints - Should be public
test_security "POST /auth/signup (no auth - should work)" "POST" "/auth/signup" '{"username":"publicuser","email":"public@test.com","password":"password123","role":"USER"}' "" "200"
test_security "POST /auth/signin (no auth - should work)" "POST" "/auth/signin" '{"username":"testuser","password":"password123"}' "" "200"

echo -e "\n${YELLOW}🎯 Security Test Summary${NC}"
echo "=================================="
echo -e "✅ Passed: ${GREEN}$PASS_COUNT${NC}"
echo -e "❌ Failed: ${RED}$FAIL_COUNT${NC}"

if [ $FAIL_COUNT -eq 0 ]; then
    echo -e "\n${GREEN}🎉 All security tests passed! Role-based access control is working correctly.${NC}"
    exit 0
else
    echo -e "\n${RED}⚠️ Some security tests failed. Please review the access control configuration.${NC}"
    exit 1
fi
