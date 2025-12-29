#!/bin/bash
# Extended Feature Test Suite
# Tests previously untested features

echo "============================================"
echo "  HR SYSTEM - EXTENDED FEATURE TEST SUITE"
echo "============================================"
echo ""

PASS_COUNT=0
FAIL_COUNT=0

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

# Setup: Create test users and company
echo "=== SETUP: Creating test environment ===" && echo ""

USER1_RESPONSE=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "exttest1_'$(date +%s)'@test.com", "password": "Test123", "fullName": "Extended Test User 1", "phone": "0977777771"}')
TOKEN1=$(echo "$USER1_RESPONSE" | jq -r '.token')
echo "User 1 created with token"

USER2_RESPONSE=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "exttest2_'$(date +%s)'@test.com", "password": "Test123", "fullName": "Extended Test User 2", "phone": "0977777772"}')
TOKEN2=$(echo "$USER2_RESPONSE" | jq -r '.token')
echo "User 2 created with token"

COMPANY_RESPONSE=$(curl -s -X POST http://localhost:8080/api/companies \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN1" \
  -d '{"name": "Extended Test Company"}')
COMPANY_ID=$(echo "$COMPANY_RESPONSE" | jq -r '.id')
echo "Company created: ID=$COMPANY_ID"

GROUP_RESPONSE=$(curl -s -X POST http://localhost:8080/api/groups \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN1" \
  -d "{\"companyId\": $COMPANY_ID, \"groupName\": \"Extended Test Group\", \"payCycleMode\": 1}")
GROUP_ID=$(echo "$GROUP_RESPONSE" | jq -r '.id')
echo "Group created: ID=$GROUP_ID"
echo ""

# Get account IDs
ACCOUNT1_ID=$(curl -s -X GET http://localhost:8080/api/companies/$COMPANY_ID/members \
  -H "Authorization: Bearer $TOKEN1" | jq -r '.[0].id')
echo "Account 1 ID: $ACCOUNT1_ID"
echo ""

echo "=== PHASE 1: LEAVE REQUEST WORKFLOW ===" && echo ""

# Test 1: Create Leave Request
echo "Test 1: Create leave request"
LEAVE_CREATE=$(curl -s -X POST http://localhost:8080/api/leave \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN1" \
  -d '{
    "startDate": "2025-12-27",
    "endDate": "2025-12-28",
    "reason": "Personal leave",
    "type": "ANNUAL"
  }')
LEAVE_ID=$(echo "$LEAVE_CREATE" | jq -r '.id // empty')
LEAVE_STATUS=$(echo "$LEAVE_CREATE" | jq -r '.status // empty')
check_test "Create Leave Request" "200" "$([ ! -z "$LEAVE_ID" ] && echo "200" || echo "error")"
echo "Leave ID: $LEAVE_ID, Status: $LEAVE_STATUS"
echo ""

# Test 2: Get Own Leaves
echo "Test 2: Get own leave requests"
OWN_LEAVES=$(curl -s -X GET "http://localhost:8080/api/leave?accountId=$ACCOUNT1_ID" \
  -H "Authorization: Bearer $TOKEN1")
LEAVES_COUNT=$(echo "$OWN_LEAVES" | jq 'length' 2>/dev/null || echo "0")
check_test "Get Own Leaves" "200" "$([ "$LEAVES_COUNT" -ge 1 ] && echo "200" || echo "error")"
echo "Leaves count: $LEAVES_COUNT"
echo ""

# Test 3: Update Leave (Approval workflow)
if [ ! -z "$LEAVE_ID" ] && [ "$LEAVE_ID" != "null" ]; then
    echo "Test 3: Update leave request (approval)"
    LEAVE_UPDATE=$(curl -s -X PUT http://localhost:8080/api/leave/$LEAVE_ID \
      -H "Content-Type: application/json" \
      -H "Authorization: Bearer $TOKEN1" \
      -d '{
        "status": "APPROVED",
        "approverNote": "Approved for personal reasons"
      }')
    UPDATED_STATUS=$(echo "$LEAVE_UPDATE" | jq -r '.status // empty')
    check_test "Update/Approve Leave" "200" "$([ "$UPDATED_STATUS" = "APPROVED" ] && echo "200" || echo "error")"
    echo "Updated status: $UPDATED_STATUS"
else
    echo "⚠️  Skipping Test 3: No leave ID available"
    ((FAIL_COUNT++))
fi
echo ""

echo "=== PHASE 2: COMPANY MEMBER MANAGEMENT ===" && echo ""

# Test 4: Get Company Members
echo "Test 4: Get company members list"
COMPANY_MEMBERS=$(curl -s -X GET http://localhost:8080/api/companies/$COMPANY_ID/members \
  -H "Authorization: Bearer $TOKEN1")
MEMBERS_COUNT=$(echo "$COMPANY_MEMBERS" | jq 'length' 2>/dev/null || echo "0")
check_test "Get Company Members" "200" "$([ "$MEMBERS_COUNT" -ge 1 ] && echo "200" || echo "error")"
echo "Company members count: $MEMBERS_COUNT"
echo ""

# Test 5: Invite Member to Company
echo "Test 5: Invite user to company"
INVITE_RESPONSE=$(curl -s -X POST http://localhost:8080/api/companies/$COMPANY_ID/members \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN1" \
  -d '{"email": "exttest2_'$(date +%s | head -c 10)'@test.com", "role": "MEMBER"}')
INVITE_STATUS=$(echo "$INVITE_RESPONSE" | jq -r '.id // .message // empty')
check_test "Invite Member to Company" "200" "$([ ! -z "$INVITE_STATUS" ] && echo "200" || echo "error")"
echo "Invite result: $INVITE_STATUS"
echo ""

echo "=== PHASE 3: GROUP MEMBER MANAGEMENT ===" && echo ""

# Test 6: Get Group Members
echo "Test 6: Get group members list"
GROUP_MEMBERS=$(curl -s -X GET http://localhost:8080/api/groups/$GROUP_ID/members \
  -H "Authorization: Bearer $TOKEN1")
GROUP_MEMBERS_COUNT=$(echo "$GROUP_MEMBERS" | jq 'length' 2>/dev/null || echo "0")
check_test "Get Group Members" "200" "$([ "$GROUP_MEMBERS_COUNT" -ge 1 ] && echo "200" || echo "error")"
echo "Group members count: $GROUP_MEMBERS_COUNT"
echo ""

# Test 7: Invite Member to Group (matching CompanyController pattern)
echo "Test 7: Invite member to group"
INVITE_EMAIL="invited$(date +%s)@test.com"
# First register this email so it exists
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "'$INVITE_EMAIL'", "password": "Test123", "fullName": "Invited User", "phone": "0911111111"}' > /dev/null

ADD_MEMBER=$(curl -s -X POST http://localhost:8080/api/groups/$GROUP_ID/members \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN1" \
  -d '{"email": "'$INVITE_EMAIL'", "isGroupAdmin": false}')
ADD_STATUS=$(echo "$ADD_MEMBER" | jq -r '.id // .message // empty')
check_test "Invite Member to Group" "200" "$([ ! -z "$ADD_STATUS" ] && echo "200" || echo "error")"
echo "Invite result: $ADD_STATUS"
echo ""

# Get the member ID for role update
MEMBER_ID=$(echo "$ADD_MEMBER" | jq -r '.id // empty')

# Test 8: Update Member Role (matching CompanyController pattern)
echo "Test 8: Update member role to admin"
if [ ! -z "$MEMBER_ID" ] && [ "$MEMBER_ID" != "null" ]; then
    ROLE_UPDATE=$(curl -s -X PUT "http://localhost:8080/api/groups/$GROUP_ID/members/$MEMBER_ID/role" \
      -H "Content-Type: application/json" \
      -H "Authorization: Bearer $TOKEN1" \
      -d '{"isGroupAdmin": true}')
    UPDATE_STATUS=$(echo "$ROLE_UPDATE" | jq -r '.isGroupAdmin // empty')
    check_test "Update Member Role" "200" "$([ "$UPDATE_STATUS" = "true" ] && echo "200" || echo "error")"
    echo "Is Group Admin: $UPDATE_STATUS"
else
    echo "⚠️  Skipping Test 8: No member ID available"
    ((FAIL_COUNT++))
fi
echo ""

echo "=== PHASE 4: DUPLICATE RESOURCE ERRORS ===" && echo ""

# Test 9: Duplicate Company Name (409)
echo "Test 9: Create duplicate company (409)"
DUPLICATE_COMPANY=$(curl -s -X POST http://localhost:8080/api/companies \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN1" \
  -d '{"name": "Extended Test Company"}')
DUP_STATUS=$(echo "$DUPLICATE_COMPANY" | jq -r '.status')
check_test "Duplicate Company Error (409)" "409" "$DUP_STATUS"
echo "Message: $(echo "$DUPLICATE_COMPANY" | jq -r '.message')"
echo ""

# Test 10: Duplicate Email Registration (409)
echo "Test 10: Register with existing email (409)"
DUPLICATE_EMAIL=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "exttest1_'$(date +%s | head -c 10)'@test.com", "password": "Test123", "fullName": "Duplicate", "phone": "0900000003"}')
DUP_EMAIL_STATUS=$(echo "$DUPLICATE_EMAIL" | jq -r '.status')
check_test "Duplicate Email Error (409)" "409" "$DUP_EMAIL_STATUS"
echo "Message: $(echo "$DUPLICATE_EMAIL" | jq -r '.message')"
echo ""

echo "=== PHASE 5: ADVANCED PERMISSION SCENARIOS ===" && echo ""

# Test 11: Non-owner tries to update company
echo "Test 11: Non-owner tries to update company (403)"
FORBIDDEN_UPDATE=$(curl -s -X PUT http://localhost:8080/api/companies/$COMPANY_ID \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN2" \
  -d '{"name": "Hacked Company"}')
FORBIDDEN_STATUS=$(echo "$FORBIDDEN_UPDATE" | jq -r '.status')
check_test "Non-owner Update Company (403)" "403" "$FORBIDDEN_STATUS"
echo "Message: $(echo "$FORBIDDEN_UPDATE" | jq -r '.message')"
echo ""

# Test 12: Non-member tries to view group
echo "Test 12: Non-member tries to view group details (403)"
FORBIDDEN_VIEW=$(curl -s -X GET http://localhost:8080/api/groups/$GROUP_ID \
  -H "Authorization: Bearer $TOKEN2")
FORBIDDEN_VIEW_STATUS=$(echo "$FORBIDDEN_VIEW" | jq -r '.status')
check_test "Non-member View Group (403)" "403" "$FORBIDDEN_VIEW_STATUS"
echo "Message: $(echo "$FORBIDDEN_VIEW" | jq -r '.message')"
echo ""

# Test 13: Try to view another user's leaves
echo "Test 13: Try to view another user's leaves (403)"
ACCOUNT2_ID=$(curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "other'$(date +%s)'@test.com", "password": "Test123", "fullName": "Other", "phone": "0988888888"}' \
  | jq -r '.accountId // "999"')
FORBIDDEN_LEAVES=$(curl -s -X GET "http://localhost:8080/api/leave?accountId=$ACCOUNT2_ID" \
  -H "Authorization: Bearer $TOKEN1")
FORBIDDEN_LEAVES_STATUS=$(echo "$FORBIDDEN_LEAVES" | jq -r '.status // "200"')
check_test "View Other User's Leaves (403)" "403" "$FORBIDDEN_LEAVES_STATUS"
echo ""

echo "=== PHASE 6: PAYROLL STATUS UPDATES ===" && echo ""

# Test 14: Calculate payroll for group
echo "Test 14: Calculate payroll"
CURRENT_MONTH=$(date +%m)
CURRENT_YEAR=$(date +%Y)
PAYROLL_CALC=$(curl -s -X POST "http://localhost:8080/api/payroll/calculate?groupId=$GROUP_ID&month=$CURRENT_MONTH&year=$CURRENT_YEAR" \
  -H "Authorization: Bearer $TOKEN1")
PAYROLL_LIST=$(echo "$PAYROLL_CALC" | jq '. | if type == "array" then . else empty end')
PAYROLL_COUNT=$(echo "$PAYROLL_LIST" | jq 'length' 2>/dev/null || echo "0")
check_test "Calculate Payroll" "200" "$([ "$PAYROLL_COUNT" -ge 0 ] && echo "200" || echo "error")"
echo "Payroll records: $PAYROLL_COUNT"
echo ""

# Test 15: Get payroll with DTO response
echo "Test 15: Get payroll list (DTO response)"
PAYROLL_GET=$(curl -s -X GET "http://localhost:8080/api/payroll/group/$GROUP_ID?month=$CURRENT_MONTH&year=$CURRENT_YEAR" \
  -H "Authorization: Bearer $TOKEN1")
PAYROLL_DTO_COUNT=$(echo "$PAYROLL_GET" | jq 'length' 2>/dev/null || echo "0")
HAS_DTO_FIELDS=$(echo "$PAYROLL_GET" | jq '.[0] | has("finalSalary")' 2>/dev/null || echo "false")
check_test "Get Payroll DTOs" "200" "$([ "$PAYROLL_DTO_COUNT" -ge 0 ] && [ "$HAS_DTO_FIELDS" = "true" ] && echo "200" || echo "error")"
echo "Payroll DTOs count: $PAYROLL_DTO_COUNT, Has DTO fields: $HAS_DTO_FIELDS"
echo ""

echo "============================================"
echo "  EXTENDED TEST SUMMARY"
echo "============================================"
echo ""
echo "✅ PASSED: $PASS_COUNT"
echo "❌ FAILED: $FAIL_COUNT"
echo "TOTAL: $((PASS_COUNT + FAIL_COUNT))"
echo ""

if [ $FAIL_COUNT -eq 0 ]; then
    echo "🎉 ALL EXTENDED TESTS PASSED!"
    exit 0
else
    echo "⚠️  SOME TESTS FAILED"
    exit 1
fi
