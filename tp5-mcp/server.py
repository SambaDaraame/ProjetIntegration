"""Serveur MCP de l'API Banque (exposée par WSO2 MI)."""
import json
import os
from decimal import Decimal
from pathlib import Path
from urllib.parse import quote

import httpx
from mcp.server.fastmcp import Context, FastMCP
from pydantic import BaseModel, Field

API = os.getenv("BANQUE_API", "http://localhost:8088/banque")
NOTIF = os.getenv("BANQUE_NOTIF", "http://localhost:5678/webhook/notification")
REGISTRE = Path(os.getenv("BANQUE_REGISTRE", Path(__file__).with_name("clients.json")))
mcp = FastMCP("banque")


class Confirmation(BaseModel):
    confirmer: bool = Field(description="Cocher pour exécuter le virement")


async def appel(methode: str, chemin: str, corps: dict | None = None) -> dict:
    async with httpx.AsyncClient(timeout=10) as http:
        r = await http.request(methode, API + chemin, json=corps)
    if r.is_error:
        raise ValueError(f"API Banque ({r.status_code}) : {r.text}")
    return r.json()


def lire_registre() -> dict:
    return json.loads(REGISTRE.read_text()) if REGISTRE.exists() else {}


@mcp.tool()
async def consulter_solde(numero_compte: str) -> dict:
    """Consulte le solde d'un compte (ex. CPT1)."""
    return await appel("GET", f"/solde/{quote(numero_compte, safe='')}")


@mcp.tool()
async def ajouter_client(nom: str, prenom: str, email: str, solde_initial: float) -> dict:
    """Ajoute un client et ouvre son compte."""
    if solde_initial < 0:
        raise ValueError("Le solde initial doit être positif ou nul")
    r = await appel("POST", "/clients", {"nom": nom, "prenom": prenom, "email": email,
                                         "soldeInitial": round(solde_initial, 2)})
    registre = lire_registre()
    registre[str(r["clientId"])] = {"nom": nom, "prenom": prenom, "email": email,
                                    "numeroCompte": r["numeroCompte"]}
    REGISTRE.write_text(json.dumps(registre, indent=2))
    return r


@mcp.tool()
async def effectuer_virement(compte_source: str, compte_destination: str, montant: float,
                             ctx: Context, email_client: str = "client@example.com") -> dict:
    """Effectue un virement après confirmation explicite de l'utilisateur."""
    valeur = Decimal(str(montant))
    if not valeur.is_finite() or valeur <= 0 or valeur != valeur.quantize(Decimal("0.01")):
        raise ValueError("Montant invalide (positif, 2 décimales au maximum)")
    try:
        reponse = await ctx.elicit(
            message=f"Confirmer le virement de {valeur} de {compte_source} vers {compte_destination} ?",
            schema=Confirmation)
    except Exception:
        # Refus par défaut : sans confirmation possible, aucun argent ne bouge.
        return {"statut": "ANNULE", "message": "Ce client MCP ne permet pas la confirmation"}
    if reponse.action != "accept" or not reponse.data.confirmer:
        return {"statut": "ANNULE", "message": "Virement non confirmé par l'utilisateur"}
    resultat = await appel("POST", "/transferts", {"compteSource": compte_source,
                                                   "compteDestination": compte_destination,
                                                   "montant": float(valeur)})
    # Le virement est fait : un échec de notification ne doit pas le faire paraître raté.
    try:
        async with httpx.AsyncClient(timeout=5) as http:
            (await http.post(NOTIF, json={"email": email_client, "source": compte_source,
                                          "destination": compte_destination,
                                          "montant": float(valeur)})).raise_for_status()
        resultat["notification"] = "envoyée à n8n"
    except httpx.HTTPError:
        resultat["notification"] = "échec"
    return resultat


@mcp.resource("banque://clients/{id}")
def fiche_client(id: str) -> str:
    """Fiche d'un client ajouté par ce serveur."""
    client = lire_registre().get(id)
    if client is None:
        raise ValueError("Client inconnu")
    return json.dumps(client, ensure_ascii=False)


@mcp.prompt(name="analyse_de_compte", title="Analyse de compte")
def analyse_de_compte(numero_compte: str) -> str:
    return (f"Analyse de compte : consulte le solde du compte {numero_compte} avec consulter_solde, "
            "résume la situation et signale un solde faible. N'effectue aucun virement.")


if __name__ == "__main__":
    mcp.run()
