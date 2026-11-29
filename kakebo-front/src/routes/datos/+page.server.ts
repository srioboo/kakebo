import { importBankFile } from '$lib/api';
import { fail } from '@sveltejs/kit';
import type { PageServerLoad } from './$types';

export const load: PageServerLoad = async () => {
	return {};
};

export const actions = {
	import: async ({ request }) => {
		const formData = await request.formData();
		const file = formData.get('file');

		if (!(file instanceof File) || file.size === 0) {
			return fail(400, { error: 'Selecciona un fichero CSV o Excel para importar' });
		}

		try {
			const summary = await importBankFile(file);
			return { success: true, summary };
		} catch (error) {
			const errorMessage = error instanceof Error ? error.message : 'Error al importar el fichero';
			return fail(500, { error: errorMessage });
		}
	},
};
