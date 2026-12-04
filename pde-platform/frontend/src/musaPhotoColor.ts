const acceptedMimeTypes = ["image/jpeg", "image/png", "image/webp"];
const maxPhotoBytes = 5 * 1024 * 1024;
const colors = ["VERMELHO", "LARANJA", "AMARELO", "VERDE", "AZUL", "ROXO"];

export async function readMusaPhotoColor(file: File): Promise<string> {
  if (!acceptedMimeTypes.includes(file.type) || !file.size || file.size > maxPhotoBytes)
    throw new Error("Use uma foto JPEG, PNG ou WebP de até 5 MB.");

  const bitmap = await createImageBitmap(file).catch(() => {
    throw new Error("Não foi possível abrir esta foto. Escolha outro arquivo.");
  });
  try {
    const canvas = document.createElement("canvas");
    canvas.width = canvas.height = 24;
    const context = canvas.getContext("2d");
    if (!context) throw new Error("A leitura de cor está indisponível neste navegador.");

    const width = Math.max(1, bitmap.width / 3);
    const height = Math.max(1, bitmap.height / 3);
    context.drawImage(bitmap, (bitmap.width - width) / 2, (bitmap.height - height) / 2, width, height, 0, 0, 24, 24);
    const pixels = context.getImageData(0, 0, 24, 24).data;
    const counts = new Map<string, number>();
    let samples = 0;
    for (let offset = 0; offset < pixels.length; offset += 4) {
      if (pixels[offset + 3] < 240) continue;
      const color = classifyColor(pixels[offset], pixels[offset + 1], pixels[offset + 2]);
      counts.set(color, (counts.get(color) ?? 0) + 1);
      samples++;
    }
    const mainColor = [...counts].find(([, count]) => count >= pixels.length / 8 && count > samples * 0.6);
    if (!mainColor)
      throw new Error("Centralize uma peça com uma única cor e tente outra foto.");
    return mainColor[0];
  } finally {
    bitmap.close();
  }
}

function classifyColor(red: number, green: number, blue: number): string {
  const max = Math.max(red, green, blue);
  const min = Math.min(red, green, blue);
  const range = max - min;
  if (max < 40 || range < 24) return "NEUTRA";

  let hue: number;
  if (max === red) hue = 60 * ((green - blue) / range);
  else if (max === green) hue = 60 * (2 + (blue - red) / range);
  else hue = 60 * (4 + (red - green) / range);

  hue = (hue + 360) % 360;
  const bounds = [15, 45, 70, 165, 255, 345];
  return colors[bounds.findIndex((bound) => hue < bound)] ?? colors[0];
}
