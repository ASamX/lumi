// Serves the Lumi download page, the privacy page and the current APK from one Worker.
const APK = "lumi-0.1.0.apk";
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === "/" || url.pathname === "/index.html") return env.ASSETS.fetch(new Request(new URL("/index.html", url), request));
    return env.ASSETS.fetch(request);
  }
};
