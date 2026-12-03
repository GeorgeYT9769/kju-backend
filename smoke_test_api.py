"""Create sample data and smoke-test every documented Kju API endpoint.

Run with: python smoke_test_api.py --base-url http://localhost:8080
Set the API_PASSWORD environment variable to the same password as the API.

The API has no delete endpoints for branches, services, or tickets. This script
therefore leaves a uniquely named branch, service, and completed ticket; it
removes the desk and desk-service assignment it creates.
"""

import argparse
import json
import os
import string
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid


class ApiClient:
    def __init__(self, base_url, timeout, password):
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout
        if not password:
            raise ValueError("Set the API_PASSWORD environment variable before running this test")
        self.password = password

    def request(self, method, path, body=None, expected_status=(200,)):
        data = None
        headers = {
            "Accept": "application/json",
            "X-API-Password": self.password,
        }
        if body is not None:
            data = json.dumps(body).encode("utf-8")
            headers["Content-Type"] = "application/json"

        request = urllib.request.Request(
            self.base_url + path,
            data=data,
            headers=headers,
            method=method,
        )
        try:
            with urllib.request.urlopen(request, timeout=self.timeout) as response:
                status = response.status
                response_body = response.read().decode("utf-8")
        except urllib.error.HTTPError as error:
            status = error.code
            response_body = error.read().decode("utf-8", errors="replace")
        except urllib.error.URLError as error:
            raise RuntimeError(f"{method} {path}: could not reach API: {error}") from error

        if status not in expected_status:
            raise RuntimeError(
                f"{method} {path}: expected HTTP {expected_status}, got {status}: {response_body}"
            )

        result = json.loads(response_body) if response_body else None
        print(f"PASS {method:6} {path} -> HTTP {status}")
        return result, status


def require(condition, message):
    if not condition:
        raise RuntimeError(message)


def encoded(value):
    return urllib.parse.quote(str(value), safe="")


def create_service(client, service_name, active_services):
    occupied_prefixes = {
        str(service.get("prefix", "")).upper() for service in active_services
    }
    candidates = [
        prefix for prefix in string.ascii_uppercase if prefix not in occupied_prefixes
    ]
    candidates.extend(
        prefix for prefix in string.ascii_uppercase if prefix in occupied_prefixes
    )

    for prefix in candidates:
        service, status = client.request(
            "POST",
            "/services",
            {"name": service_name, "prefix": prefix},
            expected_status=(200, 409),
        )
        if status == 200:
            return service
        print(f"INFO prefix {prefix} is already in use; trying another")

    raise RuntimeError("Could not find an unused service prefix (A-Z)")


def run_smoke_test(client):
    token = uuid.uuid4().hex[:12].upper()
    branch_name = f"API Smoke {token}"
    branch_code = f"T{token}"
    service_name = f"API Smoke Service {token}"
    desk_number = 1

    branches, _ = client.request("GET", "/branches")
    require(isinstance(branches, list), "GET /branches did not return a JSON array")

    branch, _ = client.request(
        "POST",
        "/branches",
        {"name": branch_name, "code": branch_code, "isActive": True},
    )
    branch_id = branch["id"]
    require(branch["code"] == branch_code, "Created branch has the wrong code")

    found_branch, _ = client.request("GET", f"/branches/{encoded(branch_name)}")
    require(found_branch["id"] == branch_id, "Branch lookup by name returned the wrong branch")
    found_branch, _ = client.request("GET", f"/branches/code/{encoded(branch_code)}")
    require(found_branch["id"] == branch_id, "Branch lookup by code returned the wrong branch")

    active_services, _ = client.request("GET", "/services")
    require(isinstance(active_services, list), "GET /services did not return a JSON array")
    service = create_service(client, service_name, active_services)
    service_id = service["id"]
    service_prefix = service["prefix"]

    services, _ = client.request("GET", "/services")
    require(any(item["id"] == service_id for item in services), "New service missing from active list")
    found_service, _ = client.request("GET", f"/services/{service_id}")
    require(found_service["id"] == service_id, "Service lookup by ID returned the wrong service")
    found_service, _ = client.request("GET", f"/services/name/{encoded(service_name)}")
    require(found_service["id"] == service_id, "Service lookup by name returned the wrong service")
    found_service, _ = client.request("GET", f"/services/prefix/{encoded(service_prefix)}")
    require(found_service["id"] == service_id, "Service lookup by prefix returned the wrong service")

    desk, _ = client.request(
        "POST", "/desks", {"branchId": branch_id, "deskNumber": desk_number}
    )
    desk_id = desk["id"]
    found_desk, _ = client.request("GET", f"/desks/{desk_id}")
    require(found_desk["id"] == desk_id, "Desk lookup by ID returned the wrong desk")
    branch_desks, _ = client.request("GET", f"/branches/{branch_id}/desks")
    require(any(item["id"] == desk_id for item in branch_desks), "New desk missing from branch list")
    found_desk, _ = client.request(
        "GET", f"/branches/{branch_id}/desks/{desk_number}"
    )
    require(found_desk["id"] == desk_id, "Desk lookup by branch and number returned the wrong desk")

    desk, _ = client.request(
        "PATCH", f"/desks/{desk_id}/status", {"status": "IDLE"}
    )
    require(desk["status"] == "IDLE", "Desk status was not updated to IDLE")

    desk_services, _ = client.request("GET", f"/desks/{desk_id}/services")
    require(desk_services == [], "New desk unexpectedly has service assignments")
    service_desks, _ = client.request("GET", f"/services/{service_id}/desks")
    require(not any(item["id"] == desk_id for item in service_desks), "New service unexpectedly has this desk")

    _, _ = client.request("PUT", f"/desks/{desk_id}/services/{service_id}", expected_status=(204,))
    desk_services, _ = client.request("GET", f"/desks/{desk_id}/services")
    require(any(item["id"] == service_id for item in desk_services), "Service assignment is missing")
    service_desks, _ = client.request("GET", f"/services/{service_id}/desks")
    require(any(item["id"] == desk_id for item in service_desks), "Desk assignment is missing")

    ticket, _ = client.request(
        "POST",
        "/tickets",
        {"branchCode": branch_code, "servicePrefix": service_prefix},
    )
    ticket_number = ticket["ticketNumber"]
    require(ticket["branchCode"] == branch_code, "Created ticket has the wrong branch")
    require(ticket["called"] is False and ticket["done"] is False, "New ticket has unexpected status")

    ticket_path = f"/branches/{encoded(branch_code)}/tickets/{ticket_number}"
    found_ticket, _ = client.request("GET", ticket_path)
    require(found_ticket["ticketNumber"] == ticket_number, "Ticket lookup returned the wrong ticket")
    all_active, _ = client.request("GET", "/tickets/active")
    require(any(item["ticketNumber"] == ticket_number and item["branchCode"] == branch_code for item in all_active),
            "New ticket missing from global active list")
    branch_active_path = f"/branches/{encoded(branch_code)}/tickets/active"
    waiting_path = f"/branches/{encoded(branch_code)}/tickets/waiting"
    desk_tickets_path = f"/branches/{encoded(branch_code)}/desks/{desk_number}/tickets"
    branch_active, _ = client.request("GET", branch_active_path)
    require(any(item["ticketNumber"] == ticket_number for item in branch_active),
            "New ticket missing from branch active list")
    waiting, _ = client.request("GET", waiting_path)
    require(any(item["ticketNumber"] == ticket_number for item in waiting),
            "New ticket missing from waiting list")
    desk_tickets, _ = client.request("GET", desk_tickets_path)
    require(not any(item["ticketNumber"] == ticket_number for item in desk_tickets),
            "Uncalled ticket unexpectedly appears in desk ticket list")

    called_ticket, _ = client.request(
        "POST",
        f"{ticket_path}/call",
        {"deskNumber": desk_number},
    )
    require(called_ticket["called"] is True, "Ticket was not marked called")
    require(called_ticket["deskNumber"] == desk_number, "Ticket was assigned to the wrong desk")
    waiting, _ = client.request("GET", waiting_path)
    require(not any(item["ticketNumber"] == ticket_number for item in waiting),
            "Called ticket still appears in waiting list")
    desk_tickets, _ = client.request("GET", desk_tickets_path)
    require(any(item["ticketNumber"] == ticket_number for item in desk_tickets),
            "Called ticket missing from desk ticket list")

    _, _ = client.request(
        "DELETE", f"/desks/{desk_id}/services/{service_id}", expected_status=(204,)
    )
    desk_services, _ = client.request("GET", f"/desks/{desk_id}/services")
    require(not any(item["id"] == service_id for item in desk_services),
            "Service assignment still exists after deletion")
    service_desks, _ = client.request("GET", f"/services/{service_id}/desks")
    require(not any(item["id"] == desk_id for item in service_desks),
            "Desk assignment still exists after deletion")

    completed_ticket, _ = client.request(
        "PATCH", f"{ticket_path}/done", {"done": True}
    )
    require(completed_ticket["done"] is True, "Ticket was not marked done")
    found_ticket, _ = client.request("GET", ticket_path)
    require(found_ticket["done"] is True, "Completed ticket lookup did not report done")
    for path in ("/tickets/active", branch_active_path, waiting_path, desk_tickets_path):
        remaining, _ = client.request("GET", path)
        require(
            not any(
                item["ticketNumber"] == ticket_number and item["branchCode"] == branch_code
                for item in remaining
            ),
            f"Completed ticket still appears in {path}",
        )

    _, _ = client.request("DELETE", f"/desks/{desk_id}", expected_status=(204,))

    print("\nAll documented API endpoints passed.")
    print(f"Created branch: {branch_name} ({branch_code}), id={branch_id}")
    print(f"Created service: {service_name} (prefix={service_prefix}), id={service_id}")
    print(f"Created ticket: {service_prefix}{ticket_number:03d}; it is marked done.")
    print("The desk and service assignment were removed; branch, service, and ticket remain in the database.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://localhost:8080", help="API base URL")
    parser.add_argument("--timeout", type=float, default=5.0, help="HTTP timeout in seconds")
    args = parser.parse_args()

    try:
        run_smoke_test(ApiClient(args.base_url, args.timeout, os.environ.get("API_PASSWORD")))
    except (RuntimeError, KeyError, TypeError, ValueError, json.JSONDecodeError) as error:
        print(f"\nSMOKE TEST FAILED: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())