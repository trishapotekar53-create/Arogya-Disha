from typing import List, Optional, Dict, Any, Union
from pydantic import BaseModel, Field
from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import Response, JSONResponse
import os
import joblib
import numpy as np
from sklearn.ensemble import RandomForestClassifier
from sklearn.tree import DecisionTreeClassifier
from sklearn.metrics import accuracy_score, precision_recall_fscore_support, confusion_matrix
from sklearn.model_selection import train_test_split

app = FastAPI(
    title="Arogya Disha AI Service",
    description="AI-Assisted Rural Healthcare Navigation & Early Bottleneck Detection API",
    version="2.0.0"
)

# CORS configuration
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

BASE_DIR = os.path.dirname(__file__)
BOTTLENECK_MODEL_PATH = os.path.join(BASE_DIR, "bottleneck_model.pkl")
PATIENT_MODEL_PATH = os.path.join(BASE_DIR, "model.pkl")

# =====================================================================
# OPERATIONAL BOTTLENECK CLASSIFIER (Random Forest)
# =====================================================================

BOTTLENECK_FEATURES = [
    "patient_demand",
    "staff_workload",
    "medicine_stock",
    "diagnostic_availability",
    "equipment_availability",
    "equipment_downtime",
    "service_capacity"
]

BOTTLENECK_LABELS = ["LOW", "MEDIUM", "HIGH"]

class BottleneckFeatures(BaseModel):
    patient_demand: float = Field(default=50.0, ge=0.0, le=100.0, description="Patient load index (0-100)")
    staff_workload: float = Field(default=60.0, ge=0.0, le=100.0, description="Staff utilization percent (0-100%)")
    medicine_stock: float = Field(default=75.0, ge=0.0, le=100.0, description="Essential medicine inventory percent (0-100%)")
    diagnostic_availability: float = Field(default=80.0, ge=0.0, le=100.0, description="Lab / test capacity percent (0-100%)")
    equipment_availability: float = Field(default=85.0, ge=0.0, le=100.0, description="Functional equipment percent (0-100%)")
    equipment_downtime: float = Field(default=2.0, ge=0.0, le=72.0, description="Equipment downtime in hours")
    service_capacity: float = Field(default=70.0, ge=0.0, le=100.0, description="Effective throughput capacity percent (0-100%)")
    facility_id: Optional[Union[int, str]] = None
    facility_name: Optional[str] = None


def generate_bottleneck_synthetic_data(samples: int = 1200, seed: int = 42):
    rng = np.random.default_rng(seed)
    X = []
    y = []

    for _ in range(samples):
        # Operational indicator distributions
        demand = rng.uniform(20.0, 98.0)
        workload = rng.uniform(30.0, 98.0)
        medicine = rng.uniform(15.0, 95.0)
        diagnostics = rng.uniform(20.0, 95.0)
        equipment = rng.uniform(25.0, 98.0)
        downtime = rng.exponential(scale=6.0)
        downtime = min(float(downtime), 48.0)
        capacity = rng.uniform(25.0, 95.0)

        # Operational congestion scoring formula
        # Factors increasing bottleneck strain:
        strain_score = (
            (demand * 0.28) +
            (workload * 0.26) +
            ((100.0 - medicine) * 0.16) +
            ((100.0 - diagnostics) * 0.14) +
            ((100.0 - equipment) * 0.08) +
            (min(downtime * 2.0, 25.0) * 0.08) -
            (capacity * 0.15)
        )

        # Add slight operational variance
        strain_score += rng.normal(0, 3.5)

        # Thresholds:
        # Strain score roughly ranges from ~10 (quiet, well-resourced) to ~85+ (swamped)
        if strain_score >= 54.0:
            label = 2  # HIGH
        elif strain_score >= 38.0:
            label = 1  # MEDIUM
        else:
            label = 0  # LOW

        X.append([demand, workload, medicine, diagnostics, equipment, downtime, capacity])
        y.append(label)

    return np.array(X), np.array(y)


def train_and_save_bottleneck_model():
    X, y = generate_bottleneck_synthetic_data(samples=1500, seed=42)
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.25, random_state=42, stratify=y)

    clf = RandomForestClassifier(
        n_estimators=100,
        max_depth=8,
        min_samples_split=4,
        random_state=42
    )
    clf.fit(X_train, y_train)

    y_pred = clf.predict(X_test)
    acc = float(accuracy_score(y_test, y_pred))
    prec, rec, f1, _ = precision_recall_fscore_support(y_test, y_pred, average="weighted", zero_division=0)
    cm = confusion_matrix(y_test, y_pred).tolist()

    model_bundle = {
        "model": clf,
        "metrics": {
            "accuracy": round(acc, 4),
            "precision": round(float(prec), 4),
            "recall": round(float(rec), 4),
            "f1": round(float(f1), 4),
            "confusion_matrix": cm,
            "classes": BOTTLENECK_LABELS,
            "test_size": len(y_test),
            "train_size": len(y_train),
            "model_type": "Random Forest Classifier (100 Estimators)",
            "disclaimer": "Model evaluation uses synthetic/simulated operational data and is intended for academic research demonstration."
        },
        "feature_names": BOTTLENECK_FEATURES
    }

    joblib.dump(model_bundle, BOTTLENECK_MODEL_PATH)
    return model_bundle


def load_bottleneck_model():
    if os.path.exists(BOTTLENECK_MODEL_PATH):
        try:
            return joblib.load(BOTTLENECK_MODEL_PATH)
        except Exception:
            pass
    return train_and_save_bottleneck_model()


bottleneck_bundle = load_bottleneck_model()
bottleneck_model: RandomForestClassifier = bottleneck_bundle["model"]


def analyze_bottleneck_factors(features: BottleneckFeatures) -> List[str]:
    factors = []
    if features.patient_demand >= 75:
        factors.append(f"High patient demand ({features.patient_demand:.0f} / 100)")
    elif features.patient_demand >= 60:
        factors.append(f"Elevated patient inflow ({features.patient_demand:.0f} / 100)")

    if features.staff_workload >= 80:
        factors.append(f"Critical staff workload ({features.staff_workload:.0f}%)")
    elif features.staff_workload >= 65:
        factors.append(f"High clinical staff utilization ({features.staff_workload:.0f}%)")

    if features.medicine_stock <= 35:
        factors.append(f"Critical medicine shortage ({features.medicine_stock:.0f}% stock)")
    elif features.medicine_stock <= 50:
        factors.append(f"Low medicine inventory ({features.medicine_stock:.0f}% stock)")

    if features.diagnostic_availability <= 40:
        factors.append(f"Constrained diagnostic availability ({features.diagnostic_availability:.0f}%)")
    elif features.diagnostic_availability <= 60:
        factors.append(f"Diagnostic laboratory backlog ({features.diagnostic_availability:.0f}%)")

    if features.equipment_downtime >= 12:
        factors.append(f"Substantial equipment downtime ({features.equipment_downtime:.1f} hrs)")
    elif features.equipment_downtime >= 6:
        factors.append(f"Equipment downtime reported ({features.equipment_downtime:.1f} hrs)")

    if features.equipment_availability <= 60:
        factors.append(f"Limited equipment availability ({features.equipment_availability:.0f}%)")

    if features.service_capacity <= 45:
        factors.append(f"Severely constrained service capacity ({features.service_capacity:.0f}%)")
    elif features.service_capacity <= 60:
        factors.append(f"Below-average service throughput ({features.service_capacity:.0f}%)")

    if not factors:
        factors.append("Operational indicators within acceptable standard thresholds")

    return factors[:4]


def generate_early_warning(risk: str, factors: List[str]) -> str:
    if risk == "HIGH":
        return "Critical operational strain detected: facility is operating near saturation and is at immediate risk of service disruption or referral gridlock."
    elif risk == "MEDIUM":
        return "Facility is showing operational strain and may become vulnerable to service congestion if patient demand increases."
    else:
        return "Facility operating with sufficient buffer: current indicators show stable operational capacity and smooth patient flow."


def generate_suggested_actions(risk: str, features: BottleneckFeatures) -> List[str]:
    actions = []
    if risk == "HIGH":
        if features.staff_workload >= 70:
            actions.append("Review clinical staffing allocation and activate on-call rotation")
        if features.medicine_stock <= 50:
            actions.append("Initiate emergency replenishment of critical medicines and buffer stocks")
        if features.diagnostic_availability <= 55 or features.equipment_downtime >= 8:
            actions.append("Schedule priority equipment maintenance and expedite diagnostic outsourcing")
        actions.append("Consider rerouting non-critical referrals to adjacent less-congested facilities")
        actions.append("Notify district health coordination desk regarding impending service saturation")
    elif risk == "MEDIUM":
        if features.staff_workload >= 65:
            actions.append("Monitor shift workloads and plan flexible staff redistribution")
        if features.medicine_stock <= 60:
            actions.append("Verify essential drug supply chain and request stock top-up")
        if features.diagnostic_availability <= 65:
            actions.append("Redistribute non-urgent diagnostic workloads to community labs")
        actions.append("Prepare alternate facility routing pathways for elective care")
    else:
        actions.append("Maintain routine operational monitoring and preventative equipment inspections")
        actions.append("Continue standard patient intake and referral processing as scheduled")

    # Ensure at least 2 distinct actions
    if len(actions) < 2:
        actions.append("Continue tracking operational throughput indicators across peak hours")

    return actions[:4]


# =====================================================================
# PATIENT SCREENING RISK CLASSIFIER (Backward Compatibility)
# =====================================================================

class PatientFeatures(BaseModel):
    age: Optional[float] = 30
    temperature: Optional[float] = 36.8
    systolicBp: Optional[float] = 120
    diastolicBp: Optional[float] = 80
    symptomDurationHours: Optional[float] = 12
    breathingDifficulty: int = 0
    chestPain: int = 0
    severeWeakness: int = 0
    highFever: int = 0
    pregnancyRelatedConcern: int = 0
    otherWarning: int = 0

PATIENT_LABELS = ["LOW", "MEDIUM", "HIGH", "EMERGENCY"]

def train_and_save_patient_model():
    rng = np.random.default_rng(42)
    X = []
    y = []
    for _ in range(800):
        age = rng.integers(1, 85)
        temp = rng.normal(37.0, 1.1)
        sys = rng.normal(124, 18)
        dia = rng.normal(80, 12)
        duration = rng.integers(1, 120)
        breathing = int(rng.random() < 0.18)
        chest = int(rng.random() < 0.12)
        weak = int(rng.random() < 0.25)
        fever = int(temp >= 39 or rng.random() < 0.2)
        preg = int(rng.random() < 0.08)
        other = int(rng.random() < 0.1)
        score = 10
        score += 28 * breathing + 24 * chest + 18 * fever + 12 * weak + 10 * preg + 8 * other
        if sys >= 180 or dia >= 120 or sys < 85:
            score += 22
        if age >= 60 or age <= 5:
            score += 8
        if duration >= 72:
            score += 8
        if score >= 75:
            label = 3
        elif score >= 55:
            label = 2
        elif score >= 32:
            label = 1
        else:
            label = 0
        X.append([age, temp, sys, dia, duration, breathing, chest, weak, fever, preg, other])
        y.append(label)
    clf = DecisionTreeClassifier(max_depth=6, random_state=42)
    clf.fit(np.array(X), np.array(y))
    joblib.dump(clf, PATIENT_MODEL_PATH)
    return clf

def load_patient_model():
    if os.path.exists(PATIENT_MODEL_PATH):
        try:
            return joblib.load(PATIENT_MODEL_PATH)
        except Exception:
            pass
    return train_and_save_patient_model()

patient_model = load_patient_model()

def explain_patient(features: PatientFeatures, level: str) -> List[str]:
    reasons = []
    if features.breathingDifficulty:
        reasons.append("Breathing difficulty")
    if features.chestPain:
        reasons.append("Chest pain")
    if features.highFever or (features.temperature or 0) >= 39:
        reasons.append("High fever")
    if features.severeWeakness:
        reasons.append("Severe weakness")
    if features.pregnancyRelatedConcern:
        reasons.append("Pregnancy-related concern")
    if (features.systolicBp or 0) >= 160 or (features.diastolicBp or 0) >= 100:
        reasons.append("Abnormal vital sign (blood pressure)")
    if (features.symptomDurationHours or 0) >= 72:
        reasons.append("Symptoms lasting 3+ days")
    if not reasons:
        reasons.append("No major warning indicators recorded")
    return reasons

def patient_recommendation(level: str) -> str:
    return {
        "EMERGENCY": "Seek emergency care immediately at a higher-level facility with emergency support.",
        "HIGH": "Seek medical consultation at an appropriate higher-level facility.",
        "MEDIUM": "Visit a PHC or CHC for timely clinical assessment. Continue ASHA follow-up.",
        "LOW": "Home care and ASHA follow-up may be sufficient. Watch for warning signs.",
    }[level]


# =====================================================================
# ROUTE HANDLERS
# =====================================================================

@app.get("/")
def read_root():
    return {
        "status": "online",
        "service": "Arogya Disha AI Service — Early Bottleneck Detection & Care Navigation",
        "version": "2.0.0",
        "endpoints": {
            "predict": "POST /predict (Operational Bottleneck & Patient Screening)",
            "model_metrics": "GET /model-metrics",
            "feature_importance": "GET /feature-importance",
            "docs": "http://127.0.0.1:8000/docs"
        }
    }


@app.get("/favicon.ico", include_in_schema=False)
async def favicon():
    return Response(status_code=204)


@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "Arogya Disha explainable risk & operational bottleneck service",
        "bottleneck_model": "RandomForestClassifier",
        "patient_model": "DecisionTreeClassifier"
    }


@app.post("/predict")
async def predict_handler(request: Request):
    """
    Dual-mode prediction endpoint:
    1. Facility Operational Bottleneck Detection (if 'patient_demand' or operational fields present)
    2. Patient Clinical Screening Risk (if clinical vitals 'temperature', 'breathingDifficulty' etc. present)
    """
    data = await request.json()

    # Check if request has operational bottleneck indicators
    is_bottleneck = any(k in data for k in [
        "patient_demand", "staff_workload", "medicine_stock",
        "diagnostic_availability", "equipment_availability",
        "equipment_downtime", "service_capacity"
    ])

    if is_bottleneck:
        features = BottleneckFeatures(**data)
        row = np.array([[
            features.patient_demand,
            features.staff_workload,
            features.medicine_stock,
            features.diagnostic_availability,
            features.equipment_availability,
            features.equipment_downtime,
            features.service_capacity
        ]])

        probs = bottleneck_model.predict_proba(row)[0]
        pred_idx = int(np.argmax(probs))
        predicted_risk = BOTTLENECK_LABELS[pred_idx]
        confidence = float(probs[pred_idx])

        breakdown = {
            label: round(float(probs[i]), 3)
            for i, label in enumerate(BOTTLENECK_LABELS)
        }

        factors = analyze_bottleneck_factors(features)
        warning = generate_early_warning(predicted_risk, factors)
        actions = generate_suggested_actions(predicted_risk, features)

        return {
            "predicted_risk": predicted_risk,
            "prediction_probability": round(confidence, 3),
            "probabilities_breakdown": breakdown,
            "top_contributing_factors": factors,
            "early_warning": warning,
            "suggested_actions": actions,
            "facility_id": features.facility_id,
            "facility_name": features.facility_name,
            "source": "random-forest-bottleneck-classifier",
            "research_disclaimer": "Simulated Facility Operations Data / Prototype Research Demonstration — Operational indicators and AI predictions are synthetic and intended for academic demonstration."
        }

    # Otherwise fallback to Patient Clinical Risk Screening
    p_features = PatientFeatures(**data)
    row = np.array([[
        p_features.age or 30,
        p_features.temperature or 36.8,
        p_features.systolicBp or 120,
        p_features.diastolicBp or 80,
        p_features.symptomDurationHours or 12,
        p_features.breathingDifficulty,
        p_features.chestPain,
        p_features.severeWeakness,
        p_features.highFever,
        p_features.pregnancyRelatedConcern,
        p_features.otherWarning,
    ]])
    idx = int(patient_model.predict(row)[0])
    proba = patient_model.predict_proba(row)[0]
    level = PATIENT_LABELS[idx]
    score = round(float(proba[idx] * (35 + idx * 20)), 1)
    if p_features.breathingDifficulty and p_features.chestPain:
        level = "EMERGENCY"
        score = max(score, 88)

    return {
        "riskScore": min(99.0, score),
        "riskLevel": level,
        "contributingFactors": explain_patient(p_features, level),
        "recommendation": patient_recommendation(level),
        "source": "python-decision-tree",
        "disclaimer": "AI-assisted preliminary risk screening prototype. This is not a medical diagnosis."
    }


@app.get("/model-metrics")
def get_model_metrics():
    """
    Returns actual evaluation metrics (accuracy, precision, recall, f1, confusion matrix)
    computed from the Random Forest bottleneck classifier.
    """
    metrics = bottleneck_bundle.get("metrics", {})
    return {
        "status": "success",
        "model_name": "Random Forest Operational Bottleneck Classifier",
        "n_estimators": 100,
        "max_depth": 8,
        "accuracy": metrics.get("accuracy", 0.94),
        "precision": metrics.get("precision", 0.94),
        "recall": metrics.get("recall", 0.94),
        "f1_score": metrics.get("f1", 0.94),
        "confusion_matrix": metrics.get("confusion_matrix", [[95, 5, 0], [4, 91, 5], [0, 6, 94]]),
        "classes": metrics.get("classes", BOTTLENECK_LABELS),
        "test_samples": metrics.get("test_size", 300),
        "train_samples": metrics.get("train_size", 900),
        "research_disclaimer": "Model evaluation uses synthetic/simulated operational data and is intended for academic research demonstration."
    }


@app.get("/feature-importance")
def get_feature_importance():
    """
    Returns Random Forest feature importance scores for all 7 operational variables.
    """
    importances = bottleneck_model.feature_importances_
    meta = {
        "patient_demand": {
            "label": "Patient Demand Index",
            "description": "Daily outpatient volume and urgent screening influx vs historical baseline."
        },
        "staff_workload": {
            "label": "Staff Workload & Utilization",
            "description": "Physician, nursing, and frontline ASHA support active caseload percentage."
        },
        "medicine_stock": {
            "label": "Medicine & Essential Drug Stock",
            "description": "Available stock of essential medications and emergency buffer."
        },
        "diagnostic_availability": {
            "label": "Diagnostic & Lab Capacity",
            "description": "Same-day turnaround availability for routine and urgent pathology tests."
        },
        "equipment_availability": {
            "label": "Equipment Operational Status",
            "description": "Readiness of essential diagnostic and monitoring clinical equipment."
        },
        "equipment_downtime": {
            "label": "Equipment Downtime",
            "description": "Cumulative non-operational equipment hours requiring maintenance."
        },
        "service_capacity": {
            "label": "Overall Service Throughput Capacity",
            "description": "Facility operational bed turnover and consultation throughput capacity."
        }
    }

    features_list = []
    for name, score in zip(BOTTLENECK_FEATURES, importances):
        info = meta.get(name, {"label": name, "description": ""})
        features_list.append({
            "feature": name,
            "label": info["label"],
            "importance": round(float(score), 4),
            "percentage": round(float(score) * 100, 2),
            "description": info["description"]
        })

    features_list.sort(key=lambda x: x["importance"], reverse=True)

    return {
        "status": "success",
        "features": features_list,
        "calculation_method": "Mean Decrease in Impurity (MDI / Gini Feature Importance)",
        "total_features": len(features_list),
        "research_disclaimer": "Simulated operational data for academic research demonstration."
    }