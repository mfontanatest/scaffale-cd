//! avvisi davanti a un api finto, su una porta locale.

use std::sync::Arc;

use avvisi::{AppState, Clock, Reminders, app};
use axum::{Extension, Json, Router, body::Body, extract::Path, http::{Request, StatusCode}, routing::get};
use chrono::NaiveDate;
use http_body_util::BodyExt;
use serde_json::{Value, json};
use tower::ServiceExt;

// L'orologio dei test è fermo all'ultimo giorno di ottobre: domani è un altro mese. Così il caso
// più difficile si prova ogni giorno, e «domani» è una data scritta per intero.
fn today() -> NaiveDate {
    NaiveDate::from_ymd_opt(2026, 10, 31).unwrap()
}

fn tomorrow() -> NaiveDate {
    NaiveDate::from_ymd_opt(2026, 11, 1).unwrap()
}

// api finto: i prestiti `first` e `first + 1` scadono domani, `first + 2` dopodomani.
async fn fake_api(first: i64) -> String {
    let after = NaiveDate::from_ymd_opt(2026, 11, 2).unwrap();
    let api = Router::new()
        .route(
            "/api/reminders",
            get(move || async move {
                Json(json!([
                    { "id": first, "inventoryNumber": "001009", "cardNumber": "VV00001", "dueOn": tomorrow() },
                    { "id": first + 1, "inventoryNumber": "001010", "cardNumber": "VV00001", "dueOn": tomorrow() },
                    { "id": first + 2, "inventoryNumber": "001011", "cardNumber": "VV00001", "dueOn": after }
                ]))
            }),
        )
        .route(
            "/api/members/{card}",
            get(|Path(card): Path<String>| async move {
                Json(json!({ "cardNumber": card, "firstName": "Anna", "lastName": "Rossi",
                             "email": "anna.rossi@example.org" }))
            }),
        );
    let listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    tokio::spawn(async move { axum::serve(listener, api).await.unwrap() });
    url
}

// Un avvisi nuovo, con il suo registro dei promemoria e l'orologio fermo.
fn avvisi(api_url: &str) -> Router {
    let clock: Clock = Arc::new(today);
    let state = AppState { api_url: api_url.to_string(), client: reqwest::Client::new() };
    app(state).layer(Extension(clock))
}

async fn get_reminders(avvisi: &Router) -> Reminders {
    let response = avvisi
        .clone()
        .oneshot(Request::get("/reminders").body(Body::empty()).unwrap())
        .await
        .unwrap();
    assert_eq!(response.status(), 200);
    let body = response.into_body().collect().await.unwrap().to_bytes();
    serde_json::from_slice(&body).unwrap()
}

#[tokio::test]
async fn prepares_the_reminders_for_tomorrow() {
    let reminders = get_reminders(&avvisi(&fake_api(7).await)).await;

    assert_eq!(reminders.date, tomorrow());
    let ids: Vec<i64> = reminders.reminders.iter().map(|r| r.loan_id).collect();
    assert_eq!(ids, vec![7, 8]);
    assert_eq!(
        serde_json::to_value(&reminders.reminders[0]).unwrap()["text"],
        json!("Gentile Anna Rossi, il prestito della copia 001009 scade domani, 01/11/2026.") as Value
    );
}

#[tokio::test]
async fn does_not_repeat_a_reminder() {
    let avvisi = avvisi(&fake_api(17).await);

    let first = get_reminders(&avvisi).await;
    let second = get_reminders(&avvisi).await;

    assert_eq!(first.reminders.len(), 2);
    assert!(second.reminders.is_empty());
}

// api finto con una risposta fissa per l'elenco dei prestiti: lo stato HTTP e il corpo.
async fn api_answering(status: StatusCode, loans: Value) -> String {
    let api = Router::new().route(
        "/api/reminders",
        get(move || {
            let loans = loans.clone();
            async move { (status, Json(loans)) }
        }),
    );
    let listener = tokio::net::TcpListener::bind("127.0.0.1:0").await.unwrap();
    let url = format!("http://{}", listener.local_addr().unwrap());
    tokio::spawn(async move { axum::serve(listener, api).await.unwrap() });
    url
}

#[tokio::test]
async fn no_loans_no_reminders() {
    let reminders = get_reminders(&avvisi(&api_answering(StatusCode::OK, json!([])).await)).await;

    assert_eq!(reminders.date, tomorrow());
    assert!(reminders.reminders.is_empty());
}

#[tokio::test]
async fn reports_an_error_of_api() {
    let avvisi = avvisi(&api_answering(StatusCode::INTERNAL_SERVER_ERROR, json!({})).await);

    let response = avvisi
        .oneshot(Request::get("/reminders").body(Body::empty()).unwrap())
        .await
        .unwrap();

    assert_eq!(response.status(), 502);
    let body = response.into_body().collect().await.unwrap().to_bytes();
    let error: Value = serde_json::from_slice(&body).unwrap();
    assert!(error["error"].as_str().unwrap().starts_with("api non risponde"));
}

#[tokio::test]
async fn answers_on_health() {
    // /health non chiede niente ad api: l'indirizzo non serve.
    let response = avvisi("http://127.0.0.1:9")
        .oneshot(Request::get("/health").body(Body::empty()).unwrap())
        .await
        .unwrap();

    assert_eq!(response.status(), 200);
    assert_eq!(response.into_body().collect().await.unwrap().to_bytes(), "ok");
}
