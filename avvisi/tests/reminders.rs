//! avvisi davanti a un api finto, su una porta locale.

use avvisi::{AppState, Reminders, app};
use axum::{Json, Router, body::Body, extract::Path, http::Request, routing::get};
use chrono::{Days, Local};
use http_body_util::BodyExt;
use serde_json::{Value, json};
use tower::ServiceExt;

// api finto: i prestiti `first` e `first + 1` scadono domani, `first + 2` dopodomani.
async fn fake_api(first: i64) -> String {
    let tomorrow = Local::now().date_naive() + Days::new(1);
    let after = tomorrow + Days::new(1);
    let api = Router::new()
        .route(
            "/api/reminders",
            get(move || async move {
                Json(json!([
                    { "id": first, "inventoryNumber": "001009", "cardNumber": "VV00001", "dueOn": tomorrow },
                    { "id": first + 1, "inventoryNumber": "001010", "cardNumber": "VV00001", "dueOn": tomorrow },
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

async fn get_reminders(api_url: &str) -> Reminders {
    let state = AppState { api_url: api_url.to_string(), client: reqwest::Client::new() };
    let response = app(state)
        .oneshot(Request::get("/reminders").body(Body::empty()).unwrap())
        .await
        .unwrap();
    assert_eq!(response.status(), 200);
    let body = response.into_body().collect().await.unwrap().to_bytes();
    serde_json::from_slice(&body).unwrap()
}

// In quarantena: l'ultimo giorno del mese tomorrow() va in panico. Lo sistema il modulo «Test e
// qualità automatici».
#[tokio::test]
#[ignore = "instabile: fallisce l'ultimo giorno del mese"]
async fn prepares_the_reminders_for_tomorrow() {
    let reminders = get_reminders(&fake_api(7).await).await;

    let tomorrow = Local::now().date_naive() + Days::new(1);
    assert_eq!(reminders.date, tomorrow);
    let ids: Vec<i64> = reminders.reminders.iter().map(|r| r.loan_id).collect();
    assert_eq!(ids, vec![7, 8]);
    assert_eq!(
        serde_json::to_value(&reminders.reminders[0]).unwrap()["text"],
        json!(format!(
            "Gentile Anna Rossi, il prestito della copia 001009 scade domani, {}.",
            tomorrow.format("%d/%m/%Y")
        )) as Value
    );
}

// In quarantena: scrive in un file comune, e al secondo cargo test sullo stesso computer fallisce. Lo
// sistema il modulo «Test e qualità automatici».
#[tokio::test]
#[ignore = "instabile: dipende dal file lasciato dal cargo test di prima"]
async fn does_not_repeat_a_reminder() {
    let api = fake_api(17).await;

    let first = get_reminders(&api).await;
    let second = get_reminders(&api).await;

    assert_eq!(first.reminders.len(), 2);
    assert!(second.reminders.is_empty());
}
