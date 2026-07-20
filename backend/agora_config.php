<?php
/**
 * Agora VoIP configuration.
 * Fill these using your Agora Console values.
 */

// Required
const AGORA_APP_ID = '972d1793aade4ebe821f915d109e8c8c';
const AGORA_APP_CERTIFICATE = '11d6211b92fb4227acfc04fac543fe8c';

// Optional security: set a private key and send it in header X-AGORA-API-KEY
// Leave empty to disable this check.
const AGORA_TOKEN_API_KEY = '';

// Defaults
const AGORA_DEFAULT_EXPIRE_SECONDS = 3600; // 1 hour
const AGORA_MIN_EXPIRE_SECONDS = 60;
const AGORA_MAX_EXPIRE_SECONDS = 86400;
