const candidatePath = "/experiences/musa-consultor-pwa-v1/agent-validation";

self.addEventListener("activate", (event) => {
  event.waitUntil(self.clients.claim());
});

// A retomada depende da sessão online. Não persiste respostas nem intercepta APIs.
self.addEventListener("fetch", (event) => {
  const url = new URL(event.request.url);
  if (
    event.request.mode !== "navigate" ||
    url.origin !== self.location.origin ||
    url.pathname !== candidatePath
  )
    return;

  event.respondWith(
    fetch(event.request, { cache: "no-store" }).catch(
      () =>
        new Response(
          "Sem conexão. Volte quando estiver online para abrir seu espaço privado.",
          {
            status: 503,
            headers: {
              "Content-Type": "text/plain; charset=utf-8",
              "Cache-Control": "private, no-store",
            },
          },
        ),
    ),
  );
});
