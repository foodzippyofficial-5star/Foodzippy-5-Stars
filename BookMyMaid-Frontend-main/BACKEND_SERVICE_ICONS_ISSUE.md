# Service Icons Not Showing - Backend Issue Report

Date: 2026-05-05

## Summary
Service icons are not rendering on the User Home screen. The app falls back to a generic icon when image fetch fails.

## Impact
- Service grid shows placeholder icons instead of service images.
- Reduces UI quality and makes services harder to distinguish.

## Client Context (App Behavior)
Relevant client logic is in [lib/screens/home_screen.dart](lib/screens/home_screen.dart).

- Services are fetched via AuthApi.getServices and mapped to `imageUrl`/`image_url`.
- Base URL is `http://184.168.98.37` (see [lib/api/api_constants.dart](lib/api/api_constants.dart)).
- For image requests to `api.prontobe.com`, the app sets:
  - `Host: api.prontobe.com`
  - `Authorization: Bearer <token>` (if available)
  - `Accept: image/*`
- URL candidates are generated, including:
  - direct URL
  - `/public` prefixed URL
  - `http://api.prontobe.com/<path>` and `https://api.prontobe.com/<path>`
  - `http://184.168.98.37/<path>` (and `/public/<path>`)
- If GET response is not 2xx or content-type is not image, the image is not shown.

## Observed Behavior
- Service icons are missing in the grid.
- Client prints logs like:
  - `[Home] Image fetch failed (<url>): <status>`

## Likely Root Causes (Backend)
1. `image_url`/`imageUrl` field is empty or missing for services.
2. `image_url` points to a path that returns 404 (missing `/public` prefix or bad path).
3. Host routing mismatch between `api.prontobe.com` and `184.168.98.37`.
4. Image endpoint requires auth but rejects the bearer token or does not accept the `Host` header.
5. Image response has incorrect `Content-Type` (not `image/*`).

## Backend Checks / Action Items
1. **Verify response**
   - Ensure `/api/services` returns a valid `image_url` for each service.
2. **Verify image accessibility**
   - Test URLs from the API response directly in a browser/curl.
   - Expected: HTTP 200 and `Content-Type: image/*`.
3. **Public storage path**
   - If using storage, confirm `/public/storage/...` or `/public/...` is correct and publicly readable.
4. **Host routing**
   - Ensure requests with `Host: api.prontobe.com` are routed correctly, even when hitting `http://184.168.98.37`.
5. **Auth for image endpoints**
   - If images are protected, ensure bearer token is accepted and returns 200.
   - If public, ensure no auth is required.

## Expected API Example
```json
{
  "id": 123,
  "name": "Kitchen Cleaning",
  "image_url": "https://api.prontobe.com/public/storage/services/kitchen.png"
}
```

## Notes
If the backend provides correct, publicly accessible `image_url` values, the client will display service icons without changes.
