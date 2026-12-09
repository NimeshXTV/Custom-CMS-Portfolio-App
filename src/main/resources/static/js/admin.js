document.querySelectorAll("form[data-confirm]").forEach((form) =>
  form.addEventListener("submit", (event) => {
    if (!window.confirm(form.dataset.confirm)) event.preventDefault();
  }),
);
const portraitEditor = document.querySelector("[data-portrait-editor]");
if (portraitEditor) {
  const canvas = portraitEditor.querySelector("canvas");
  const context = canvas.getContext("2d");
  const fileInput = portraitEditor.querySelector('input[type="file"]');
  const zoomInput = portraitEditor.querySelector('#portrait-zoom');
  const zoomOutput = portraitEditor.querySelector('output[for="portrait-zoom"]');
  const cropXInput = portraitEditor.querySelector('input[name="cropX"]');
  const cropYInput = portraitEditor.querySelector('input[name="cropY"]');
  const crop = (portraitEditor.dataset.crop || "0.5,0.5,1.5").split(",").map(Number);
  let centerX = Number.isFinite(crop[0]) ? crop[0] : 0.5;
  let centerY = Number.isFinite(crop[1]) ? crop[1] : 0.5;
  zoomInput.value = Number.isFinite(crop[2]) ? crop[2] : 1.5;
  let photo;
  let objectUrl;
  let dragging;

  function drawPortrait() {
    if (!photo) return;
    const zoom = Number(zoomInput.value);
    const side = Math.min(photo.naturalWidth, photo.naturalHeight) / zoom;
    const left = Math.max(0, Math.min(centerX * photo.naturalWidth - side / 2, photo.naturalWidth - side));
    const top = Math.max(0, Math.min(centerY * photo.naturalHeight - side / 2, photo.naturalHeight - side));
    centerX = (left + side / 2) / photo.naturalWidth;
    centerY = (top + side / 2) / photo.naturalHeight;
    cropXInput.value = centerX;
    cropYInput.value = centerY;
    zoomOutput.value = `${zoom.toFixed(2).replace(/0$/, "").replace(/\.$/, "")}×`;
    context.clearRect(0, 0, canvas.width, canvas.height);
    context.drawImage(photo, left, top, side, side, 0, 0, canvas.width, canvas.height);
    canvas.hidden = false;
    portraitEditor.querySelector(".admin-photo-empty")?.remove();
  }

  function loadPortrait(url) {
    const image = new Image();
    image.onload = () => { photo = image; drawPortrait(); };
    image.onerror = () => { canvas.hidden = true; };
    image.src = url;
  }

  if (portraitEditor.dataset.source) loadPortrait(portraitEditor.dataset.source);
  fileInput.addEventListener("change", () => {
    if (objectUrl) URL.revokeObjectURL(objectUrl);
    if (!fileInput.files[0]) return;
    objectUrl = URL.createObjectURL(fileInput.files[0]);
    centerX = centerY = 0.5;
    zoomInput.value = 1.5;
    loadPortrait(objectUrl);
  });
  zoomInput.addEventListener("input", drawPortrait);
  portraitEditor.querySelector("[data-reset-crop]").addEventListener("click", () => {
    centerX = centerY = 0.5;
    zoomInput.value = 1.5;
    drawPortrait();
  });
  canvas.addEventListener("pointerdown", (event) => {
    dragging = { x: event.clientX, y: event.clientY };
    canvas.setPointerCapture(event.pointerId);
  });
  canvas.addEventListener("pointermove", (event) => {
    if (!dragging || !photo) return;
    const side = Math.min(photo.naturalWidth, photo.naturalHeight) / Number(zoomInput.value);
    const width = canvas.getBoundingClientRect().width;
    centerX -= (event.clientX - dragging.x) * side / (width * photo.naturalWidth);
    centerY -= (event.clientY - dragging.y) * side / (width * photo.naturalHeight);
    dragging = { x: event.clientX, y: event.clientY };
    drawPortrait();
  });
  canvas.addEventListener("pointerup", () => { dragging = null; });
  canvas.addEventListener("pointercancel", () => { dragging = null; });
  canvas.addEventListener("keydown", (event) => {
    const movements = { ArrowLeft: [1, 0], ArrowRight: [-1, 0], ArrowUp: [0, 1], ArrowDown: [0, -1] };
    if (!movements[event.key] || !photo) return;
    event.preventDefault();
    const side = Math.min(photo.naturalWidth, photo.naturalHeight) / Number(zoomInput.value);
    centerX += movements[event.key][0] * side / (20 * photo.naturalWidth);
    centerY += movements[event.key][1] * side / (20 * photo.naturalHeight);
    drawPortrait();
  });
}
const articleEditor = document.querySelector("#article-editor");
if (articleEditor) {
  const body = document.querySelector("#body");
  const form = articleEditor.closest("form");
  const preview = document.querySelector("#article-preview");
  const previewContent = document.querySelector("#article-preview-content");
  const imagePicker = document.querySelector("#article-image-file");
  articleEditor.innerHTML = body.value;
  const pending = new Set();
  const csrf = form.querySelector('input[name="_csrf"]')?.value;
  let imageError = false;

  async function cleanedHtml(html) {
    const data = new FormData();
    data.append("body", html);
    if (csrf) data.append("_csrf", csrf);
    const response = await fetch("/admin/article-preview", { method: "POST", body: data });
    if (!response.ok) throw new Error("The article could not be prepared. Please try again.");
    return response.text();
  }
  async function uploadImage(file) {
    if (!file || file.size > 5 * 1024 * 1024 || !["image/png", "image/jpeg", "image/webp"].includes(file.type)) {
      throw new Error("Use a PNG, JPEG, or WebP image smaller than 5 MB.");
    }
    if (file.type === "image/webp") {
      const bitmap = await createImageBitmap(file);
      const canvas = document.createElement("canvas");
      canvas.width = bitmap.width;
      canvas.height = bitmap.height;
      canvas.getContext("2d").drawImage(bitmap, 0, 0);
      bitmap.close();
      file = await new Promise((resolve) => canvas.toBlob(resolve, "image/png"));
      if (!file || file.size > 5 * 1024 * 1024) throw new Error("The pasted image is too large.");
    }
    const data = new FormData();
    data.append("file", file);
    if (csrf) data.append("_csrf", csrf);
    const response = await fetch("/admin/article-images", { method: "POST", body: data });
    if (!response.ok) throw new Error("The image could not be uploaded.");
    return await response.text();
  }

  async function importMediumImage(url) {
    const data = new FormData();
    data.append("url", url);
    if (csrf) data.append("_csrf", csrf);
    const response = await fetch("/admin/article-images/import", { method: "POST", body: data });
    if (!response.ok) throw new Error("A Medium image could not be copied. Save it locally and use the image button.");
    return await response.text();
  }

  function track(promise) {
    const tracked = promise.catch((error) => {
      imageError = true;
      window.alert(error.message);
    }).finally(() => pending.delete(tracked));
    pending.add(tracked);
  }

  document.querySelector("#article-add-image").addEventListener("click", () => imagePicker.click());
  imagePicker.addEventListener("change", () => {
    const file = imagePicker.files[0];
    if (!file) return;
    track(uploadImage(file).then((url) => {
      const paragraph = document.createElement("p");
      const image = document.createElement("img");
      image.src = url;
      image.alt = "";
      paragraph.append(image);
      articleEditor.append(paragraph);
      imagePicker.value = "";
    }));
  });

  function dataImageToFile(src) {
    const match = /^data:(image\/(?:png|jpeg|webp));base64,(.*)$/i.exec(src);
    if (!match) return null;
    const raw = atob(match[2]);
    const bytes = Uint8Array.from(raw, (letter) => letter.charCodeAt(0));
    return new File([bytes], "pasted-image", { type: match[1].toLowerCase() });
  }

  const uploadingImages = new WeakSet();
  articleEditor.addEventListener("paste", (event) => {
    if (event.clipboardData?.getData("text/html") || event.clipboardData?.getData("text/plain")) return;
    const image = [...(event.clipboardData?.files || [])].find((file) => file.type.startsWith("image/"));
    if (!image) return;
    event.preventDefault();
    track(uploadImage(image).then((url) => {
      const element = document.createElement("img");
      element.src = url;
      element.alt = "";
      articleEditor.append(element);
    }));
  });
  function uploadPastedImages() {
    for (const image of articleEditor.querySelectorAll("img")) {
      if (uploadingImages.has(image)) continue;
      if (image.src.startsWith("data:image/")) {
        const file = dataImageToFile(image.src);
        if (!file) continue;
        uploadingImages.add(image);
        track(uploadImage(file).then((url) => { image.src = url; }));
      } else if (new URL(image.src, location.href).hostname === "miro.medium.com") {
        uploadingImages.add(image);
        track(importMediumImage(image.src).then((url) => { image.src = url; }));
      }
    }
  }
  articleEditor.addEventListener("paste", () => setTimeout(uploadPastedImages, 0));
  uploadPastedImages();

  document.querySelector("#article-preview-button").addEventListener("click", async () => {
    await Promise.allSettled([...pending]);
    try {
      previewContent.innerHTML = await cleanedHtml(articleEditor.innerHTML);
      preview.hidden = false;
      preview.scrollIntoView({ behavior: "smooth", block: "start" });
    } catch (error) {
      window.alert(error.message);
    }
  });

  form.addEventListener("submit", async (event) => {
    uploadPastedImages();
    if (pending.size) {
      event.preventDefault();
      await Promise.allSettled([...pending]);
      if (!imageError) form.requestSubmit();
      return;
    }
    const externalImage = [...articleEditor.querySelectorAll("img")].find((image) =>
      !image.src.startsWith(`${location.origin}/files/`) &&
      !image.src.startsWith(`${location.origin}/images/articles/`));
    if (externalImage) {
      event.preventDefault();
      window.alert("One image is still external or could not be copied. Save it locally, then insert it with the image button.");
      return;
    }
    body.value = articleEditor.textContent.trim() || articleEditor.querySelector("img")
      ? articleEditor.innerHTML : "";
  });
}
