import type { RequestHandler } from './$types';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL;

export const GET: RequestHandler = async () => {
	const response = await fetch(`${API_BASE_URL}/data/export`);

	if (!response.ok) {
		return new Response('No se pudo generar la exportación', { status: response.status });
	}

	return new Response(response.body, {
		status: 200,
		headers: {
			'Content-Type': response.headers.get('Content-Type') ?? 'text/csv; charset=UTF-8',
			'Content-Disposition':
				response.headers.get('Content-Disposition') ?? 'attachment; filename="kakebo-datos.csv"',
		},
	});
};
