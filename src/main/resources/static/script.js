
"use strict";

// ==========================================
// CYBERSHIELD - SECURITY DASHBOARD V2
// ==========================================

console.log("CyberShield : JavaScript chargé");

// Mettre à jour l'affichage du statut
function afficherStatut(element, texte, classeCSS) {
    element.textContent = texte;
    element.classList.remove("status-up", "status-down");

    if (classeCSS) {
        element.classList.add(classeCSS);
    }
}

// ==========================================
// 1. APPLICATION STATUS - SPRING BOOT
// ==========================================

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

// ==========================================
// 2. MONITORING STATUS - PROMETHEUS
// ==========================================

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

// ==========================================
// 3. CI/CD PIPELINE - GITHUB ACTIONS
// ==========================================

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
            afficherStatut(
                pipelineElement,
                "UNAVAILABLE",
                "status-down"
            );
        }

    } catch (error) {
        console.error("Erreur CI/CD Pipeline :", error);
        afficherStatut(
            pipelineElement,
            "UNAVAILABLE",
            "status-down"
        );
    }
}

// ==========================================
// 4. SECURITY STATUS
// ==========================================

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
            afficherStatut(securityElement, "EN COURS", "");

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

// ==========================================
// 5. CPU USAGE - PROMETHEUS
// ==========================================

async function verifierCPU() {
    const cpuElement = document.getElementById("cpu-usage");

    if (!cpuElement) {
        console.warn("Carte CPU Usage introuvable");
        return;
    }

    try {
        const response = await fetch("/api/metrics/cpu", {
            cache: "no-store"
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        if (
            data.status === "UP" &&
            typeof data.cpuPercent === "number" &&
            Number.isFinite(data.cpuPercent)
        ) {
            cpuElement.textContent =
                data.cpuPercent.toFixed(4) + " %";

        } else {
            cpuElement.textContent = "Non disponible";
        }

    } catch (error) {
        console.error("Erreur CPU Usage :", error);
        cpuElement.textContent = "Non disponible";
    }
}

// ==========================================
// 6. JVM MEMORY - PROMETHEUS
// ==========================================

async function verifierMemoireJVM() {
    const memoryElement = document.getElementById("jvm-memory");

    if (!memoryElement) {
        console.warn("Carte JVM Memory introuvable");
        return;
    }

    try {
        const response = await fetch("/api/metrics/memory", {
            cache: "no-store"
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        if (
            data.status === "UP" &&
            typeof data.memoryMiB === "number" &&
            Number.isFinite(data.memoryMiB)
        ) {
            memoryElement.textContent =
                data.memoryMiB.toFixed(2) + " MiB";

        } else {
            memoryElement.textContent = "Non disponible";
        }

    } catch (error) {
        console.error("Erreur JVM Memory :", error);
        memoryElement.textContent = "Non disponible";
    }
}

// ==========================================
// 7. INITIALISATION DU DASHBOARD
// ==========================================

function initialiserDashboard() {

    // Vérification des quatre statuts principaux
    verifierApplication();
    verifierMonitoring();
    verifierPipeline();
    verifierSecurite();
    verifierDetailsSecurite();

    // Premier chargement des métriques
    verifierCPU();
    verifierMemoireJVM();
    verifierHTTP();

    // NOUVEAU : premier chargement Trivy
    verifierStatistiquesTrivy();

    // Actualisation automatique des métriques
    // toutes les 10 secondes
    setInterval(verifierCPU, 10000);
    setInterval(verifierMemoireJVM, 10000);
    setInterval(verifierHTTP, 10000);

    // Actualisation des détails de sécurité
    // toutes les 60 secondes
    setInterval(verifierDetailsSecurite, 60000);

    // NOUVEAU : actualisation automatique Trivy
    // toutes les 60 secondes
    setInterval(verifierStatistiquesTrivy, 60000);

    console.log("CyberShield V2 : dashboard initialisé");
}

// Attendre le chargement du HTML
if (document.readyState === "loading") {
    document.addEventListener(
        "DOMContentLoaded",
        initialiserDashboard,
        { once: true }
    );
} else {
    initialiserDashboard();
}

// ==========================================
// 8. HTTP REQUESTS - PROMETHEUS
// ==========================================

async function verifierHTTP() {

    const httpElement = document.getElementById("http-requests");

    if (!httpElement) {
        console.warn("Carte HTTP Requests introuvable");
        return;
    }

    try {
        const response = await fetch("/api/metrics/http", {
            cache: "no-store"
        });

        if (!response.ok) {
            throw new Error("Erreur HTTP : " + response.status);
        }

        const data = await response.json();

        if (
            data.status === "UP" &&
            typeof data.httpRequests === "number" &&
            Number.isFinite(data.httpRequests)
        ) {
            httpElement.textContent =
                data.httpRequests.toLocaleString("fr-FR") + " requêtes";

        } else {
            httpElement.textContent = "Non disponible";
        }

    } catch (error) {
        console.error("Erreur HTTP Requests :", error);
        httpElement.textContent = "Non disponible";
    }
}

// ==========================================
// 9. SECURITY ANALYSIS - GITHUB ACTIONS
// ==========================================

async function verifierDetailsSecurite() {

    const outils = {
        gitleaks: document.getElementById("gitleaks-result"),
        trivy: document.getElementById("trivy-result"),
        sonarcloud: document.getElementById("sonarcloud-result")
    };

    try {
        const response = await fetch("/api/security/details", {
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

        for (const [nom, element] of Object.entries(outils)) {

            if (!element) {
                console.warn("Carte de sécurité introuvable :", nom);
                continue;
            }

            const statut = data[nom];

            if (statut === "SUCCESS") {
                afficherStatut(element, "SUCCESS", "status-up");

            } else if (statut === "FAILED") {
                afficherStatut(element, "FAILED", "status-down");

            } else {
                afficherStatut(element, "NON DISPONIBLE", "");
            }
        }

        console.log(
            "CyberShield : détails de sécurité récupérés",
            data.status
        );

    } catch (error) {

        console.error(
            "Erreur Security Analysis :",
            error
        );

        for (const element of Object.values(outils)) {
            if (element) {
                afficherStatut(
                    element,
                    "NON DISPONIBLE",
                    "status-down"
                );
            }
        }
    }
}

// ==========================================
// 10. TRIVY - STATISTIQUES DYNAMIQUES
// ==========================================

async function verifierStatistiquesTrivy() {

    const elements = {
        critical: document.getElementById("trivy-critical"),
        high: document.getElementById("trivy-high"),
        total: document.getElementById("trivy-total")
    };

    // Affichage en cas d'erreur
    function afficherIndisponible() {
        for (const element of Object.values(elements)) {
            if (element) {
                element.textContent = "Non disponible";
            }
        }
    }

    try {
        // Appel du backend Spring Boot
        const response = await fetch("/api/security/trivy-summary", {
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

        // Vérifier la disponibilité des statistiques
        if (data.status !== "UP") {
            throw new Error("Statistiques Trivy indisponibles");
        }

        // Vérifier que les résultats sont des entiers positifs ou nuls
        for (const [nom, element] of Object.entries(elements)) {
            const valeur = data[nom];

            if (
                !Number.isSafeInteger(valeur) ||
                valeur < 0
            ) {
                throw new Error(
                    "Valeur Trivy invalide : " + nom
                );
            }

            if (!element) {
                console.warn(
                    "Élément Trivy introuvable : " + nom
                );
            }
        }

        // Vérifier la cohérence des chiffres
        if (data.total !== data.critical + data.high) {
            throw new Error("Résumé Trivy incohérent");
        }

        // Afficher les chiffres dans le dashboard
        for (const [nom, element] of Object.entries(elements)) {
            if (element) {
                element.textContent = String(data[nom]);
            }
        }

        console.log(
            "CyberShield : statistiques Trivy actualisées",
            data
        );

    } catch (error) {
        console.error(
            "Erreur statistiques Trivy :",
            error
        );

        afficherIndisponible();
    }
}
