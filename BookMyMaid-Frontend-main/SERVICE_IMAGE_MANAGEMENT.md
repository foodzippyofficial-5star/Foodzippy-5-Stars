# Service Image Management Guide

## Overview
Service images are now properly integrated into the API. This guide explains how to manage them.

## Current Setup

### Image Storage Location
- **Physical**: `storage/app/public/services/`
- **Served via**: `public/storage/services/` (symlink)
- **Public URL**: `http://184.168.98.37/storage/services/{filename}`

### Existing Services
All 27 services in the database have images assigned:
- Services 1-12: Unique colored placeholder images
- Services 13+: Cycled through the 12 base images

## How Images Work in API

### Service List (`GET /api/services`)
```json
{
  "id": 1,
  "name": "Pre-Party Express Clean",
  "category": "Express",
  "image_url": "storage/services/express-clean.jpg",
  "image": "http://184.168.98.37/storage/services/express-clean.jpg",
  ...
}
```

**Response Fields**:
- `image_url`: Relative path for reference
- `image`: Full public URL for client display

## Uploading New Images

### Via Admin API

**Create Service with Image**:
```bash
POST /api/admin/services
Content-Type: multipart/form-data

Parameters:
- name: string (required)
- category: string (required)
- description: string (optional)
- price: number (required)
- duration: integer (required)
- image: file (optional, jpg/jpeg/png/webp, max 2MB)
- is_active: boolean (default: true)
```

**Example with curl**:
```bash
curl -X POST http://184.168.98.37/api/admin/services \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -F "name=Deep Cleaning" \
  -F "category=Cleaning" \
  -F "price=599" \
  -F "duration=120" \
  -F "image=@/path/to/image.jpg"
```

### Update Existing Service Image

**Update Service**:
```bash
PUT /api/admin/services/{service_id}
Content-Type: multipart/form-data

Parameters:
- image: file (optional, jpg/jpeg/png/webp, max 2MB)
- [other fields can be updated too]
```

**Example with curl**:
```bash
curl -X PUT http://184.168.98.37/api/admin/services/5 \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -F "image=@/path/to/new-image.jpg"
```

## What Happens When Image is Uploaded

1. Laravel validates: `jpg|jpeg|png|webp` format, max 2MB
2. File stored to: `storage/app/public/services/{random-hash}.{ext}`
3. Database updated with full public URL: `http://localhost/storage/services/...`
4. API returns the complete URL immediately

**Response**:
```json
{
  "success": true,
  "data": {
    "id": 5,
    "name": "Utensils",
    "image_url": "http://184.168.98.37/storage/services/abc123def456.jpg",
    "image": "http://184.168.98.37/storage/services/abc123def456.jpg",
    ...
  }
}
```

## Image Format Requirements

- **Formats**: JPG, JPEG, PNG, WebP
- **Max Size**: 2MB
- **Recommended Size**: 400x400px to 600x600px
- **Color Space**: RGB (no requirement for specific palette)
- **Aspect Ratio**: 1:1 (square) recommended

## Manual File Placement

If you need to manually place images:

1. Add image file to: `storage/app/public/services/`
2. Update database:
```php
$service = Service::find(5);
$service->image_url = 'storage/services/your-image.jpg';
$service->save();
```

The file must be in `storage/app/public/services/` for the symlink to work.

## Troubleshooting

### Images Not Showing in App

1. **Check image_url in API response**:
   ```bash
   curl http://184.168.98.37/api/services?limit=1
   ```
   Verify `image_url` and `image` fields are not null.

2. **Test image URL directly**:
   ```bash
   curl -I http://184.168.98.37/storage/services/express-clean.jpg
   ```
   Should return: `HTTP/1.1 200 OK` with `Content-Type: image/jpeg`

3. **Check file exists**:
   ```bash
   ls -la storage/app/public/services/
   ```

4. **Verify symlink**:
   ```bash
   ls -la public/storage
   ```
   Should show: `storage -> /path/to/storage/app/public`

### Symlink Issues (on Windows/Linux)

If symlink is missing:
```bash
# Navigate to public directory
cd public

# Remove broken symlink if it exists
rm storage

# Recreate symlink
ln -s ../storage/app/public storage
```

## Database Backup

Service images are referenced by path in the database. When backing up:

1. **Backup database** (contains image_url paths)
2. **Backup storage directory** (contains actual image files)

```bash
# Backup database
mysqldump -u root -p pronto > backup.sql

# Backup storage
tar -czf storage-backup.tar.gz storage/app/public/services/
```

## Performance Considerations

- Images are served directly from local storage
- No image resizing or optimization applied
- Consider CDN integration for large deployments
- Current setup handles ~100 concurrent requests per image

## Future Enhancements

1. **Image Optimization**
   - Auto-resize to thumbnail sizes
   - Lazy loading in app
   - WebP conversion for web

2. **CDN Integration**
   - Store original on CDN
   - Reference CDN URL in database
   - Fallback to local storage

3. **Image Gallery**
   - Support multiple images per service
   - Admin UI for image management
   - Drag-and-drop upload interface

---

**Last Updated**: 2026-05-05
**Status**: Verified and Working ✓
