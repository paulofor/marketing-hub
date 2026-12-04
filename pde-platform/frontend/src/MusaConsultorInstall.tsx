import { useEffect, useState } from "react";

type InstallEvent = Event & { prompt(): Promise<unknown> };

/** Oferece instalação opcional depois da orientação, na mesma sessão privada. */
export default function MusaConsultorInstall({
  valueAvailable,
}: {
  valueAvailable: boolean;
}) {
  const [offer, setOffer] = useState<InstallEvent | null>(null);
  const [installed, setInstalled] = useState(false);

  useEffect(() => {
    const capture = (event: Event) => {
      event.preventDefault();
      setOffer(event as InstallEvent);
    };
    const onInstall = () => {
      setInstalled(true);
      setOffer(null);
    };
    window.addEventListener("beforeinstallprompt", capture);
    window.addEventListener("appinstalled", onInstall);

    const manifest = document.createElement("link");
    manifest.rel = "manifest";
    manifest.href = "/musa-consultor.webmanifest";
    document.head.append(manifest);
    if ("serviceWorker" in navigator) {
      void navigator.serviceWorker
        .register("/musa-consultor-worker.js", { scope: location.pathname })
        .catch((error: unknown) =>
          console.warn("MUSA: instalação indisponível neste navegador", error),
        );
    }
    return () => {
      window.removeEventListener("beforeinstallprompt", capture);
      window.removeEventListener("appinstalled", onInstall);
      manifest.remove();
    };
  }, []);

  if (
    !valueAvailable ||
    installed ||
    window.matchMedia("(display-mode: standalone)").matches ||
    (navigator as Navigator & { standalone?: boolean }).standalone
  )
    return null;

  const isIOS = /iPhone|iPad|iPod/.test(navigator.userAgent);
  if (!offer && !isIOS) return null;

  return (
    <section className="musa-panel" aria-label="Instalação opcional">
      <p>Abra seu repertório pelo ícone do MUSA na tela inicial.</p>
      {offer ? (
        <button
          type="button"
          className="secondary"
          onClick={() => {
            setOffer(null);
            void offer
              .prompt()
              .catch((error: unknown) =>
                console.warn("MUSA: convite de instalação indisponível", error),
              );
          }}
        >
          Instalar MUSA
        </button>
      ) : (
        <p>No Safari, use Compartilhar e escolha Adicionar à Tela de Início.</p>
      )}
    </section>
  );
}
