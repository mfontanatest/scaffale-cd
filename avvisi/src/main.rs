use avvisi::{AppState, app, system_clock};
use axum::Extension;

#[tokio::main]
async fn main() {
    let api_url = std::env::var("API_URL").unwrap_or_else(|_| "http://localhost:8080".into());
    let port = std::env::var("PORT").unwrap_or_else(|_| "8080".into());
    let state = AppState {
        api_url,
        client: reqwest::Client::builder()
            .timeout(std::time::Duration::from_secs(10))
            .build()
            .unwrap(),
    };
    let listener = tokio::net::TcpListener::bind(format!("0.0.0.0:{port}")).await.unwrap();
    println!("avvisi in ascolto sulla porta {port}");
    axum::serve(listener, app(state).layer(Extension(system_clock())))
        .with_graceful_shutdown(async {
            tokio::signal::ctrl_c().await.ok();
        })
        .await
        .unwrap();
}
