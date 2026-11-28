
"use strict";

// CyberShield - Vérification de l'état du backend Spring Boot

console.log("CyberShield : JavaScript chargé");

// Mettre à jour l'affichage du statut
function afficherStatut(element, texte, classeCSS) {
    element.textContent = texte;
    element.classList.remove("status-up", "status-down");

    if (classeCSS) {
        element.classList.add(classeCSS);
    }
}

// Vérifier l'état du backend
async function verifierApplication() {
    const statusElement = document.getElementById("app-status");

    if (!statusElement) {
        console.error("CyberShield : élément app-status introuvable");
        return;
    }

    afficherStatut(statusElement, "Vérification...", "");

    try {
        const response = await fetch("/actuator/health", {
            method: "GET",
            cache: "no-store",
            headers: {
                "Accept": "application/json"
            }
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        console.log("CyberShield : état du backend =", data.status);

        if (data.status === "UP") {
            afficherStatut(statusElement, "UP", "status-up");
        } else {
            afficherStatut(statusElement, "DEGRADED", "status-down");
        }

    } catch (error) {
        console.error("CyberShield : vérification impossible", error);
        afficherStatut(statusElement, "UNAVAILABLE", "status-down");
    }
}

// Exécuter après le chargement du document HTML
if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", verifierApplication);
} else {
    verifierApplication();
}

async function verifierMonitoring() {
    const monitoringElement =
        document.getElementById("monitoring-status");

    if (!monitoringElement) {
        console.error("Carte Monitoring introuvable");
        return;
    }

    afficherStatut(monitoringElement, "Vérification...", "");

    try {
        const response = await fetch("/api/monitoring/status", {
            method: "GET",
            cache: "no-store",
            headers: {
                "Accept": "application/json"
            }
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        if (data.status === "UP") {
            afficherStatut(monitoringElement, "UP", "status-up");
        } else if (data.status === "DOWN") {
            afficherStatut(monitoringElement, "DOWN", "status-down");
        } else {
            afficherStatut(
                monitoringElement,
                "UNAVAILABLE",
                "status-down"
            );
        }

    } catch (error) {
        console.error("Erreur Monitoring :", error);
        afficherStatut(
            monitoringElement,
            "UNAVAILABLE",
            "status-down"
        );
    }
}

if (document.readyState === "loading") {
    document.addEventListener(
        "DOMContentLoaded",
        verifierMonitoring
    );
} else {
    verifierMonitoring();
}


async function verifierPipeline() {
    const pipelineElement =
        document.getElementById("pipeline-status");

    if (!pipelineElement) {
        console.error("Carte CI/CD Pipeline introuvable");
        return;
    }

    afficherStatut(pipelineElement, "Vérification...", "");

    try {
        const response = await fetch("/api/pipeline/status", {
            method: "GET",
            cache: "no-store",
            headers: {
                "Accept": "application/json"
            }
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        if (data.status === "SUCCESS") {
            afficherStatut(pipelineElement, "SUCCESS", "status-up");

        } else if (data.status === "IN_PROGRESS") {
            afficherStatut(pipelineElement, "EN COURS", "");

        } else if (data.status === "FAILED") {
            afficherStatut(pipelineElement, "FAILED", "status-down");

        } else {
            afficherStatut(pipelineElement, "UNAVAILABLE", "status-down");
        }

    } catch (error) {
        console.error("Erreur CI/CD Pipeline :", error);
        afficherStatut(pipelineElement, "UNAVAILABLE", "status-down");
    }
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", verifierPipeline);
} else {
    verifierPipeline();
}

async function verifierSecurite() {
    const securityElement =
        document.getElementById("security-status");

    if (!securityElement) {
        console.error("Carte Security Status introuvable");
        return;
    }

    afficherStatut(securityElement, "Vérification...", "");

    try {
        const response = await fetch("/api/security/status", {
            method: "GET",
            cache: "no-store",
            headers: {
                "Accept": "application/json"
            }
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        if (data.status === "CHECKS_PASSED") {
            afficherStatut(
                securityElement,
                "CHECKS PASSED",
                "status-up"
            );

        } else if (data.status === "CHECKS_FAILED") {
            afficherStatut(
                securityElement,
                "CHECKS FAILED",
                "status-down"
            );

        } else if (data.status === "IN_PROGRESS") {
            afficherStatut(
                securityElement,
                "EN COURS",
                ""
            );

        } else {
            afficherStatut(
                securityElement,
                "NON DISPONIBLE",
                "status-down"
            );
        }

    } catch (error) {
        console.error("Erreur Security Status :", error);

        afficherStatut(
            securityElement,
            "NON DISPONIBLE",
            "status-down"
        );
    }
}

if (document.readyState === "loading") {
    document.addEventListener(
        "DOMContentLoaded",
        verifierSecurite
    );
} else {
    verifierSecurite();
}
