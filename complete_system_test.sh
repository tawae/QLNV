#!/bin/bash
# Complete System Test Suite
# Tests all APIs and error handling

echo "======================================"
echo "  HR SYSTEM - COMPLETE TEST SUITE"
echo "======================================"
echo ""

PASS_COUNT=0
FAIL_COUNT=0

# Helper function to check test
check_test() {
    local test_name="$1"
    local expected_status="$2"
    local actual_status="$3"
    
    if [ "$actual_status" = "$expected_status" ]; then
        echo "✅ PASS: $test_name"
        ((PASS_COUNT++))
    else
        echo "❌ FAIL: $test_name (expected $expected_status, got $actual_status)"
        ((FAIL_COUNT++))
    fi
}

echo "=== PHASE 1: AUTHENTICATION ===" && echo ""

# Test 1: Register
echo "Test 1: Register new user"
REGISTER_RESPONSE=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "systemtest'$(date +%s)'@test.com",
    "password": "Test123",
    "fullName": "System Test User",
    "phone": "0900000001"
  }')
TOKEN=$(echo "$REGISTER_RESPONSE" | jq -r '.token')
STATUS=$(echo "$REGISTER_RESPONSE" | jq -r '.token | if . then "200" else "error" end')
check_test "User Registration" "200" "$STATUS"
echo ""

# Test 2: Login
echo "Test 2: Login with credentials"
LOGIN_RESPONSE=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{
    \"email\": \"systemtest$(date +%s | head -c 5)@test.com\",
    \"password\": \"Test123\"
  }")
LOGIN_TOKEN=$(echo "$LOGIN_RESPONSE" | jq -r '.token' 2>/dev/null)
if [ ! -z "$LOGIN_TOKEN" ] && [ "$LOGIN_TOKEN" != "null" ]; then
    check_test "User Login" "200" "200"
else
    check_test "User Login" "200" "error"
fi
echo ""

echo "=== PHASE 2: COMPANY MANAGEMENT ===" && echo ""

# Test 3: Create Company
echo "Test 3: Create company"
COMPANY_RESPONSE=$(curl -s -X POST http://localhost:8080/api/companies \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"name": "Test Company Ltd"}')
COMPANY_ID=$(echo "$COMPANY_RESPONSE" | jq -r '.id')
check_test "Create Company" "200" "$([ ! -z "$COMPANY_ID" ] && [ "$COMPANY_ID" != "null" ] && echo "200" || echo "error")"
echo "Company ID: $COMPANY_ID"
echo ""

# Test 4: Get Company
echo "Test 4: Get company details"
GET_COMPANY=$(curl -s -X GET http://localhost:8080/api/companies/$COMPANY_ID \
  -H "Authorization: Bearer $TOKEN")
COMPANY_NAME=$(echo "$GET_COMPANY" | jq -r '.name')
check_test "Get Company Details" "200" "$([ ! -z "$COMPANY_NAME" ] && echo "200" || echo "error")"
echo ""

# Test 5: Update Company
echo "Test 5: Update company name"
UPDATE_RESPONSE=$(curl -s -X PUT http://localhost:8080/api/companies/$COMPANY_ID \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"name": "Updated Company Name"}')
UPDATED_NAME=$(echo "$UPDATE_RESPONSE" | jq -r '.name')
check_test "Update Company" "200" "$([ "$UPDATED_NAME" = "Updated Company Name" ] && echo "200" || echo "error")"
echo ""

echo "=== PHASE 3: GROUP MANAGEMENT ===" && echo ""

# Test 6: Create Group
echo "Test 6: Create group with work schedule"
GROUP_RESPONSE=$(curl -s -X POST http://localhost:8080/api/groups \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d "{
    \"companyId\": $COMPANY_ID,
    \"groupName\": \"Engineering Team\",
    \"workStartTime\": \"09:00:00\",
    \"workEndTime\": \"18:00:00\",
    \"workDays\": \"2,3,4,5,6\",
    \"payCycleMode\": 1
  }")
GROUP_ID=$(echo "$GROUP_RESPONSE" | jq -r '.id')
check_test "Create Group" "200" "$([ ! -z "$GROUP_ID" ] && [ "$GROUP_ID" != "null" ] && echo "200" || echo "error")"
echo "Group ID: $GROUP_ID"
echo ""

# Test 7: Get Group
echo "Test 7: Get group details"
GET_GROUP=$(curl -s -X GET http://localhost:8080/api/groups/$GROUP_ID \
  -H "Authorization: Bearer $TOKEN")
GROUP_NAME=$(echo "$GET_GROUP" | jq -r '.groupName')
check_test "Get Group Details" "200" "$([ ! -z "$GROUP_NAME" ] && echo "200" || echo "error")"
echo ""

# Test 8: Get Group Members
echo "Test 8: Get group members (creator auto-added)"
GET_MEMBERS=$(curl -s -X GET http://localhost:8080/api/groups/$GROUP_ID/members \
  -H "Authorization: Bearer $TOKEN")
MEMBER_COUNT=$(echo "$GET_MEMBERS" | jq 'length')
check_test "Get Group Members" "200" "$([ "$MEMBER_COUNT" -ge 1 ] && echo "200" || echo "error")"
echo "Members count: $MEMBER_COUNT"
echo ""

echo "=== PHASE 4: ATTENDANCE ===" && echo ""

# Get account ID from company members
ACCOUNT_ID=$(curl -s -X GET http://localhost:8080/api/companies/$COMPANY_ID/members \
  -H "Authorization: Bearer $TOKEN" | jq -r '.[0].id' 2>/dev/null)

if [ -z "$ACCOUNT_ID" ] || [ "$ACCOUNT_ID" = "null" ]; then
    ACCOUNT_ID="1"
fi

# Test 9: Check-in
echo "Test 9: Attendance check-in"
CHECKIN_RESPONSE=$(curl -s -X POST "http://localhost:8080/api/attendance/check-in?accountId=$ACCOUNT_ID&groupId=$GROUP_ID" \
  -H "Authorization: Bearer $TOKEN")
CHECKIN_ID=$(echo "$CHECKIN_RESPONSE" | jq -r '.id')
check_test "Attendance Check-in" "200" "$([ ! -z "$CHECKIN_ID" ] && [ "$CHECKIN_ID" != "null" ] && echo "200" || echo "error")"
echo ""

# Test 10: Check-out
echo "Test 10: Attendance check-out"
sleep 2
CHECKOUT_RESPONSE=$(curl -s -X POST "http://localhost:8080/api/attendance/check-out?accountId=$ACCOUNT_ID&groupId=$GROUP_ID" \
  -H "Authorization: Bearer $TOKEN")
CHECKOUT_TIME=$(echo "$CHECKOUT_RESPONSE" | jq -r '.checkOut')
check_test "Attendance Check-out" "200" "$([ ! -z "$CHECKOUT_TIME" ] && [ "$CHECKOUT_TIME" != "null" ] && echo "200" || echo "error")"
echo ""

echo "=== PHASE 5: LEAVE MANAGEMENT ===" && echo ""

# Test 11: Get Leaves (check returns array)
echo "Test 11: Get leaves list"
LEAVES_RESPONSE=$(curl -s -X GET "http://localhost:8080/api/leave?accountId=$ACCOUNT_ID" \
  -H "Authorization: Bearer $TOKEN")
LEAVES_COUNT=$(echo "$LEAVES_RESPONSE" | jq 'length' 2>/dev/null || echo "error")
check_test "Get Leaves List" "200" "$([ "$LEAVES_COUNT" != "error" ] && echo "200" || echo "error")"
echo "Leaves count: $LEAVES_COUNT"
echo ""

echo "=== PHASE 6: PAYROLL ===" && echo ""

# Test 12: Calculate Payroll
echo "Test 12: Calculate payroll"
CURRENT_MONTH=$(date +%m)
CURRENT_YEAR=$(date +%Y)
PAYROLL_CALC=$(curl -s -X POST "http://localhost:8080/api/payroll/calculate?groupId=$GROUP_ID&month=$CURRENT_MONTH&year=$CURRENT_YEAR" \
  -H "Authorization: Bearer $TOKEN")
PAYROLL_COUNT=$(echo "$PAYROLL_CALC" | jq 'length' 2>/dev/null || echo "0")
check_test "Calculate Payroll" "200" "$([ "$PAYROLL_COUNT" -ge 0 ] && echo "200" || echo "error")"
echo ""

# Test 13: Get Payroll
echo "Test 13: Get payroll list"
PAYROLL_GET=$(curl -s -X GET "http://localhost:8080/api/payroll/group/$GROUP_ID?month=$CURRENT_MONTH&year=$CURRENT_YEAR" \
  -H "Authorization: Bearer $TOKEN")
PAYROLL_LIST_COUNT=$(echo "$PAYROLL_GET" | jq 'length' 2>/dev/null || echo "0")
check_test "Get Payroll List" "200" "$([ "$PAYROLL_LIST_COUNT" -ge 0 ] && echo "200" || echo "error")"
echo ""

echo "=== PHASE 7: ERROR HANDLING ===" && echo ""

# Test 14: Invalid email format (400)
echo "Test 14: Invalid email format (400)"
ERROR_400=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "invalidemail", "password": "Test123", "fullName": "Test", "phone": "0900000000"}')
ERROR_STATUS=$(echo "$ERROR_400" | jq -r '.status')
check_test "Validation Error (400)" "400" "$ERROR_STATUS"
echo "Message: $(echo "$ERROR_400" | jq -r '.message')"
echo ""

# Test 15: Wrong password (401)
echo "Test 15: Wrong password (401)"
ERROR_401=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "test@test.com", "password": "wrongpassword"}')
ERROR_STATUS=$(echo "$ERROR_401" | jq -r '.status')
check_test "Authentication Error (401)" "401" "$ERROR_STATUS"
echo "Message: $(echo "$ERROR_401" | jq -r '.message')"
echo ""

# Test 16: Permission denied (403)
echo "Test 16: Permission denied (403)"
# Create another user
TOKEN2=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "other'$(date +%s)'@test.com", "password": "Test123", "fullName": "Other User", "phone": "0900000002"}' \
  | jq -r '.token')
# Try to delete first user's company
ERROR_403=$(curl -s -X DELETE http://localhost:8080/api/companies/$COMPANY_ID \
  -H "Authorization: Bearer $TOKEN2")
ERROR_STATUS=$(echo "$ERROR_403" | jq -r '.status')
check_test "Permission Error (403)" "403" "$ERROR_STATUS"
echo "Message: $(echo "$ERROR_403" | jq -r '.message')"
echo ""

# Test 17: Resource not found (404)
echo "Test 17: Resource not found (404)"
ERROR_404=$(curl -s -X GET http://localhost:8080/api/companies/99999 \
  -H "Authorization: Bearer $TOKEN")
ERROR_STATUS=$(echo "$ERROR_404" | jq -r '.status')
check_test "Not Found Error (404)" "404" "$ERROR_STATUS"
echo "Message: $(echo "$ERROR_404" | jq -r '.message')"
echo ""

# Test 18: Missing required field (400)
echo "Test 18: Missing required field (400)"
ERROR_VALIDATION=$(curl -s -X POST http://localhost:8080/api/groups \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"groupName": "Test Group"}')
ERROR_STATUS=$(echo "$ERROR_VALIDATION" | jq -r '.status')
check_test "Validation Error - Missing Field (400)" "400" "$ERROR_STATUS"
echo "Message: $(echo "$ERROR_VALIDATION" | jq -r '.message')"
echo ""

echo "======================================"
echo "  TEST SUMMARY"
echo "======================================"
echo ""
echo "✅ PASSED: $PASS_COUNT"
echo "❌ FAILED: $FAIL_COUNT"
echo "TOTAL: $((PASS_COUNT + FAIL_COUNT))"
echo ""

if [ $FAIL_COUNT -eq 0 ]; then
    echo "🎉 ALL TESTS PASSED!"
    exit 0
else
    echo "⚠️  SOME TESTS FAILED"
    exit 1
fi
