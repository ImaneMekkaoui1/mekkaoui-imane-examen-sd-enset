#!/usr/bin/env python3
"""Essais avec le véritable LLM et les deux serveurs MCP démarrés."""

import json
import re
from verify_api import EVIDENCE, GATEWAY, request, record

fixture = json.loads((EVIDENCE / "fixture.json").read_text())
beneficiary = fixture["beneficiaryId"]
scenarios = [
    ("Quels sont mes bénéficiaires ?", None, "getAllBeneficiaries", "/api/beneficiaries"),
    ("Affiche les virements en attente.", None, "getTransfersByStatus", "/api/transfers/status/PENDING"),
    ("Quels sont les virements exécutés ?", None, "getTransfersByStatus", "/api/transfers/status/EXECUTED"),
    ("Donne-moi les informations du bénéficiaire sélectionné.", beneficiary, "getBeneficiaryById",
     f"/api/beneficiaries/{beneficiary}"),
    ("Quels sont les virements associés à ce bénéficiaire ?", beneficiary, "getTransfersByBeneficiary",
     f"/api/transfers/beneficiary/{beneficiary}"),
]
results = []
for message, selected, tool, path in scenarios:
    status, expected, _ = request(GATEWAY + path)
    assert status == 200, (path, status)
    if isinstance(expected, dict):
        expected = [expected]
    status, answer, _ = request(GATEWAY + "/api/chat", {"message": message, "beneficiaryId": selected})
    assert status == 200, (message, status, answer)
    assert tool in answer["tools"], (message, tool, answer)
    text = answer["answer"]
    assert "€" not in text and not re.search(r"\b[0-9]{24}\b", text), text
    assert set(re.findall(r" · ID ([0-9a-f-]{36})", text)) == {item["id"] for item in expected}, (message, text)
    for item in expected:
        line = next(row for row in text.splitlines() if row.endswith(item["id"]))
        if "amount" in item:
            amount = f"{item['amount']:.2f}".replace(".", ",")
            assert f"{amount} DH" in line and f"({item['status']})" in line, line
        else:
            assert f"{item['firstName']} {item['lastName']}" in line, line
    print(f"OK  {message} → {tool} ({len(expected)} éléments exacts)", flush=True)
    results.append({"question": message, **answer})
record("21-chatbot-api", "Questions vérifiées avec le modèle et des consultations MCP", {"scenarios": results})
