//! avvisi: chiede ad api i prestiti che scadono domani e prepara i promemoria da inviare.
//! Non invia niente: restituisce i promemoria, che il server di posta del Comune manda la sera.

use std::collections::HashSet;
use std::sync::{Arc, Mutex};

use axum::{Extension, Json, Router, extract::State, http::StatusCode, response::IntoResponse, routing::get};
use chrono::{Days, Local, NaiveDate};
use serde::{Deserialize, Serialize};

/// L'orologio di avvisi: dà la data di oggi. Il router lo riceve come `Extension`: in `main.rs`
/// l'orologio del sistema, nei test uno fermo.
pub type Clock = Arc<dyn Fn() -> NaiveDate + Send + Sync>;

/// L'orologio del sistema: la data di oggi nel fuso orario del server.
pub fn system_clock() -> Clock {
    Arc::new(|| Local::now().date_naive())
}

/// Il giorno dopo `today`, anche l'ultimo giorno del mese e dell'anno.
pub fn tomorrow(today: NaiveDate) -> NaiveDate {
    today + Days::new(1)
}

/// Un prestito come lo restituisce `GET /api/reminders` di api (il record Loan di Scaffale).
#[derive(Debug, Clone, Deserialize, Serialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct Loan {
    pub id: i64,
    pub inventory_number: String,
    pub card_number: String,
    pub due_on: NaiveDate,
}

/// Un iscritto come lo restituisce `GET /api/members/{cardNumber}` di api.
#[derive(Debug, Clone, Deserialize, Serialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct Member {
    pub card_number: String,
    pub first_name: String,
    pub last_name: String,
    pub email: Option<String>,
}

/// Un promemoria da inviare.
#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct Reminder {
    pub loan_id: i64,
    pub card_number: String,
    pub to: Option<String>,
    pub due_on: NaiveDate,
    pub text: String,
}

/// La risposta di `GET /reminders`.
#[derive(Debug, Serialize, Deserialize, PartialEq)]
pub struct Reminders {
    pub date: NaiveDate,
    pub reminders: Vec<Reminder>,
}

/// Il promemoria di un prestito.
pub fn reminder(loan: &Loan, member: &Member) -> Reminder {
    Reminder {
        loan_id: loan.id,
        card_number: loan.card_number.clone(),
        to: member.email.clone(),
        due_on: loan.due_on,
        text: format!(
            "Gentile {} {}, il prestito della copia {} scade domani, {}.",
            member.first_name,
            member.last_name,
            loan.inventory_number,
            loan.due_on.format("%d/%m/%Y")
        ),
    }
}

#[derive(Debug, thiserror::Error)]
pub enum Error {
    #[error("api non risponde: {0}")]
    Api(#[from] reqwest::Error),
}

impl IntoResponse for Error {
    fn into_response(self) -> axum::response::Response {
        (StatusCode::BAD_GATEWAY, Json(serde_json::json!({ "error": self.to_string() }))).into_response()
    }
}

/// Lo stato del servizio: dove trovare api.
pub struct AppState {
    pub api_url: String,
    pub client: reqwest::Client,
}

// Lo stato di un avvisi avviato: la configurazione e i promemoria già preparati, uno per prestito e
// scadenza. Se la sera il server di posta chiama 2 volte, non arrivano 2 promemoria uguali. Il
// registro vive con il servizio, in memoria: ogni avvisi, e quindi ogni test, ha il suo.
struct Service {
    state: AppState,
    sent: Mutex<HashSet<(i64, NaiveDate)>>,
}

async fn reminders(
    State(service): State<Arc<Service>>,
    Extension(clock): Extension<Clock>,
) -> Result<Json<Reminders>, Error> {
    let date = tomorrow(clock());
    let state = &service.state;
    let loans: Vec<Loan> = state
        .client
        .get(format!("{}/api/reminders", state.api_url))
        .send()
        .await?
        .error_for_status()?
        .json()
        .await?;
    let mut result = Vec::new();
    for loan in loans.iter().filter(|loan| loan.due_on == date) {
        if service.sent.lock().unwrap().contains(&(loan.id, loan.due_on)) {
            continue;
        }
        let member: Member = state
            .client
            .get(format!("{}/api/members/{}", state.api_url, loan.card_number))
            .send()
            .await?
            .error_for_status()?
            .json()
            .await?;
        result.push(reminder(loan, &member));
        service.sent.lock().unwrap().insert((loan.id, loan.due_on));
    }
    Ok(Json(Reminders { date, reminders: result }))
}

async fn health() -> &'static str {
    "ok"
}

/// Il router di avvisi. Vuole l'orologio come `Extension<Clock>`.
pub fn app(state: AppState) -> Router {
    let service = Service { state, sent: Mutex::default() };
    Router::new()
        .route("/reminders", get(reminders))
        .route("/health", get(health))
        .with_state(Arc::new(service))
}

// Test unitari: le funzioni da sole, senza server e senza api, con i dati scritti nel test.
#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn tomorrow_crosses_the_end_of_the_month() {
        let today = NaiveDate::from_ymd_opt(2026, 10, 31).unwrap();
        assert_eq!(tomorrow(today), NaiveDate::from_ymd_opt(2026, 11, 1).unwrap());
    }

    #[test]
    fn the_text_has_the_due_date() {
        let loan = Loan {
            id: 7,
            inventory_number: "001009".into(),
            card_number: "VV00001".into(),
            due_on: NaiveDate::from_ymd_opt(2026, 11, 2).unwrap(),
        };
        let member = Member {
            card_number: "VV00001".into(),
            first_name: "Anna".into(),
            last_name: "Rossi".into(),
            email: None,
        };
        assert!(reminder(&loan, &member).text.ends_with("scade domani, 02/11/2026."));
    }

    #[test]
    fn tomorrow_crosses_the_end_of_the_year() {
        let today = NaiveDate::from_ymd_opt(2026, 12, 31).unwrap();
        assert_eq!(tomorrow(today), NaiveDate::from_ymd_opt(2027, 1, 1).unwrap());
    }

    #[test]
    fn tomorrow_knows_the_leap_years() {
        let leap = NaiveDate::from_ymd_opt(2028, 2, 28).unwrap();
        assert_eq!(tomorrow(leap), NaiveDate::from_ymd_opt(2028, 2, 29).unwrap());
        let common = NaiveDate::from_ymd_opt(2027, 2, 28).unwrap();
        assert_eq!(tomorrow(common), NaiveDate::from_ymd_opt(2027, 3, 1).unwrap());
    }

    fn loan() -> Loan {
        Loan {
            id: 12,
            inventory_number: "002031".into(),
            card_number: "VV00042".into(),
            due_on: NaiveDate::from_ymd_opt(2026, 11, 2).unwrap(),
        }
    }

    fn member(email: Option<&str>) -> Member {
        Member {
            card_number: "VV00042".into(),
            first_name: "Paolo".into(),
            last_name: "Bianchi".into(),
            email: email.map(String::from),
        }
    }

    #[test]
    fn the_text_greets_the_member_and_names_the_copy() {
        let text = reminder(&loan(), &member(None)).text;
        assert!(text.starts_with("Gentile Paolo Bianchi, "));
        assert!(text.contains("della copia 002031"));
    }

    #[test]
    fn the_reminder_goes_to_the_email_of_the_member() {
        let with_email = reminder(&loan(), &member(Some("paolo.bianchi@example.org")));
        assert_eq!(with_email.to.as_deref(), Some("paolo.bianchi@example.org"));
        assert_eq!((with_email.loan_id, with_email.card_number.as_str()), (12, "VV00042"));
        assert_eq!(reminder(&loan(), &member(None)).to, None);
    }
}
