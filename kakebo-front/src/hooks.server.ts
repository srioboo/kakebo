import type { Handle } from '@sveltejs/kit';
import { env } from '$env/dynamic/private';
import { i18n } from '$lib/i18n';
import { configureApiBaseUrl } from '$lib/api';

// Runtime backend URL (e.g. http://kakebo-backend:9090 in Docker); falls back to
// VITE_API_BASE_URL from .env.local when unset.
configureApiBaseUrl(env.API_BASE_URL);

const handleParaglide: Handle = i18n.handle();
export const handle: Handle = handleParaglide;
