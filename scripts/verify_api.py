#!/usr/bin/env python3
"""Vérification d'intégration de la passerelle, des projections et des serveurs MCP."""

import json
import os
import time
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, urlopen

GATEWAY = os.getenv("GATEWAY_URL", "http://localhost:8080")
BENEFICIARIES = "/api/beneficiaries"
TRANSFERS = "/api/transfers"
RIB = "000000000000000000000011"
EVIDENCE = Path(os.getenv("EVIDENCE_DIR", ".data/evidence"))


def request(url, body=None, headers=None, method=None):
    data = None if body is None else json.dumps(body).encode()
    headers = {"Accept": "application/json", **(headers or {})}
    if data is not None:
        headers["Content-Type"] = "application/json"
    try:
        response = urlopen(Request(url, data, headers, method=method), timeout=100)
    except HTTPError as error:
        response = error
    with response:
        raw = response.read().decode()
        if response.headers.get("Content-Type", "").startswith("text/event-stream"):
            raw = next(line[5:].lstrip() for line in raw.splitlines() if line.startswith("data:"))
        return response.status, json.loads(raw) if raw else None, response.headers


def record(number, title, details):
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    (EVIDENCE / f"{number}.json").write_text(
        json.dumps({"title": title, **details}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"OK  {title}", flush=True)


def api(path, expected, body=None, number=None, title=None, method=None):
    status, result, headers = request(GATEWAY + path, body, method=method)
    assert status == expected, (path, expected, status, result)
    if number:
        record(number, title, {"method": method or ("POST" if body is not None else "GET"),
                               "url": GATEWAY + path, "status": status, "request": body, "response": result})
    return result, headers


def projection(path, predicate=lambda result: True):
    for _ in range(40):
        status, result, _ = request(GATEWAY + path)
        if status == 200 and predicate(result):
            return result
        assert status in {200, 404}, (path, status, result)
        time.sleep(0.25)
    raise AssertionError(f"Projection hors délai : {path}")


def mcp(url, calls):
    headers = {"Accept": "application/json, text/event-stream"}
    status, init, returned = request(url, {"jsonrpc": "2.0", "id": 1, "method": "initialize", "params": {
        "protocolVersion": "2025-03-26", "capabilities": {}, "clientInfo": {"name": "enset-validation", "version": "1.0"}
    }}, headers)
    assert status == 200 and "result" in init, (status, init)
    session = returned.get("Mcp-Session-Id")
    if session:
        headers["Mcp-Session-Id"] = session
    headers["MCP-Protocol-Version"] = init["result"]["protocolVersion"]
    status, _, _ = request(url, {"jsonrpc": "2.0", "method": "notifications/initialized"}, headers)
    assert status in {200, 202, 204}, status
    status, listing, _ = request(url, {"jsonrpc": "2.0", "id": 2, "method": "tools/list"}, headers)
    assert status == 200, listing
    assert {tool["name"] for tool in listing["result"]["tools"]} == set(calls), listing
    results = {}
    for index, (name, args) in enumerate(calls.items(), start=3):
        arguments, expected_id = args
        status, reply, _ = request(url, {
            "jsonrpc": "2.0", "id": index, "method": "tools/call", "params": {"name": name, "arguments": arguments}
        }, headers)
        assert status == 200 and "result" in reply and not reply["result"].get("isError"), (name, reply)
        assert expected_id in json.dumps(reply["result"]), (name, expected_id, reply)
        results[name] = reply["result"]
    if session:
        request(url, headers=headers, method="DELETE")
    return {"endpoint": url, "initialize": init["result"], "tools/list": list(calls), "tools/call": results}


def wait_for_services():
    required = {"BENEFICIARY-SERVICE", "TRANSFER-SERVICE", "CHAT-BOT-SERVICE", "GATEWAY-SERVICE"}
    for _ in range(45):
        status, registry, _ = request("http://localhost:8761/eureka/apps")
        apps = {app["name"] for app in registry.get("applications", {}).get("application", [])
                if any(instance["status"] == "UP" for instance in app["instance"])}
        if status == 200 and apps >= required:
            if request(GATEWAY + BENEFICIARIES)[0] == 200 and request(GATEWAY + TRANSFERS)[0] == 200:
                return apps
        time.sleep(1)
    raise AssertionError("Les services Eureka et les routes Gateway ne sont pas prêts.")


def main():
    for service in ["beneficiary-service", "transfer-service", "chat-bot-service", "gateway-service"]:
        status, config, _ = request(f"http://localhost:8888/{service}/default")
        assert status == 200 and config["propertySources"], service
    apps = wait_for_services()
    assert request("http://localhost:8024/actuator/health")[0] == 200
    api(BENEFICIARIES, 200, number="06-gateway-test", title="Liste des bénéficiaires via la Gateway")
    record("06-registry", "Configuration distante, Eureka et santé Axon", {"eureka": sorted(apps)})
    status, _, headers = request(GATEWAY + TRANSFERS, headers={
        "Origin": "http://localhost:4200", "Access-Control-Request-Method": "POST",
        "Access-Control-Request-Headers": "content-type",
    }, method="OPTIONS")
    assert status == 200 and headers.get("Access-Control-Allow-Origin") == "http://localhost:4200"

    draft = {"firstName": "Nora", "lastName": "Exemple fictif", "rib": RIB, "personType": "PHYSICAL"}
    item, headers = api(BENEFICIARIES, 202, draft, "07-beneficiary-creation-success", "Création d’un bénéficiaire physique")
    assert headers["Location"] == f"{BENEFICIARIES}/{item['id']}"
    bid = item["id"]
    person = projection(f"{BENEFICIARIES}/{bid}")
    assert person == {"id": bid, **draft}
    legal, _ = api(BENEFICIARIES, 202, {**draft, "lastName": "Entreprise fictive", "personType": "LEGAL"})
    assert projection(f"{BENEFICIARIES}/{legal['id']}")["personType"] == "LEGAL"
    api(BENEFICIARIES, 422, {**draft, "rib": "12"}, "08-invalid-rib-rejected", "RIB invalide rejeté")
    api(BENEFICIARIES, 400, {**draft, "firstName": ""})
    api(BENEFICIARIES, 400, {**draft, "personType": "UNKNOWN"})
    people, _ = api(BENEFICIARIES, 200, number="09-beneficiaries-list", title="Projection des bénéficiaires")
    assert {bid, legal["id"]} <= {item["id"] for item in people}

    draft = {"beneficiaryId": bid, "sourceAccountRib": RIB, "description": "Essai fictif",
             "amount": 150.25, "date": "2026-12-07", "transferType": "NORMAL"}
    api(TRANSFERS, 422, {**draft, "amount": 100}, "11-invalid-amount-rejected", "Montant égal à 100 DH rejeté")
    api(TRANSFERS, 422, {**draft, "amount": 99.99})
    api(TRANSFERS, 422, {**draft, "amount": 10000.01}, "12-insufficient-balance", "Solde simulé insuffisant")
    api(TRANSFERS, 404, {**draft, "beneficiaryId": "00000000-0000-0000-0000-000000000000"})
    pending, _ = api(TRANSFERS, 202, draft, "10-transfer-creation-success", "Création d’un virement normal")
    pending_id = pending["id"]
    projected = projection(f"{TRANSFERS}/{pending_id}")
    assert projected == {"id": pending_id, "status": "PENDING", **draft}
    record("13-transfer-pending", "État PENDING visible en lecture", {"response": projected, "status": 200})
    for number, action, state in [("14", "execute", "EXECUTED"), ("15", "reject", "REJECTED"), ("16", "cancel", "CANCELED")]:
        created, _ = api(TRANSFERS, 202, {**draft, "transferType": "INSTANT"})
        tid = created["id"]
        projection(f"{TRANSFERS}/{tid}", lambda row: row["status"] == "PENDING")
        api(f"{TRANSFERS}/{tid}/{action}", 202, {})
        row = projection(f"{TRANSFERS}/{tid}", lambda row: row["status"] == state)
        assert row["transferType"] == "INSTANT"
        record(f"{number}-transfer-{state.lower()}", f"Transition PENDING → {state}",
               {"method": "POST", "path": f"{TRANSFERS}/{tid}/{action}", "accepted": 202, "projection": row})
        prohibited = "cancel" if action == "execute" else "execute"
        api(f"{TRANSFERS}/{tid}/{prohibited}", 409, {}, "17-invalid-transition-rejected" if action == "execute" else None,
            "Annulation après exécution rejetée")
    associated, _ = api(f"{TRANSFERS}/beneficiary/{bid}", 200)
    assert len(associated) == 4
    pending_all, _ = api(f"{TRANSFERS}/status/PENDING", 200)
    assert pending_id in {row["id"] for row in pending_all}

    if os.getenv("SKIP_DIRECT_MCP") != "1":
        beneficiary_result = mcp(os.getenv("BENEFICIARY_MCP", "http://localhost:8081/mcp"), {
            "getAllBeneficiaries": ({}, bid),
            "getBeneficiaryById": ({"id": bid}, bid),
        })
        transfer_result = mcp(os.getenv("TRANSFER_MCP", "http://localhost:8082/mcp"), {
            "getAllTransfers": ({}, pending_id),
            "getTransferById": ({"id": pending_id}, pending_id),
            "getTransfersByBeneficiary": ({"beneficiaryId": bid}, pending_id),
            "getTransfersByStatus": ({"status": "PENDING"}, pending_id),
        })
        record("20-mcp-tools", "Découverte et appel des six outils MCP",
               {"beneficiaries": beneficiary_result, "transfers": transfer_result})
    (EVIDENCE / "fixture.json").write_text(json.dumps({"beneficiaryId": bid, "pendingId": pending_id}))
    print("Validation API terminée.", flush=True)


if __name__ == "__main__":
    main()
