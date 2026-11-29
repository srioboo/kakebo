<script lang="ts">
	import { deserialize } from '$app/forms';
	import { invalidateAll } from '$app/navigation';
	import type { ImportSummary } from '$lib/api';
	import type { ActionResult } from '@sveltejs/kit';

	let fileInput: HTMLInputElement;
	let isImporting = false;
	let importError = '';
	let importSummary: ImportSummary | null = null;

	async function handleImportSubmit(event: SubmitEvent) {
		event.preventDefault();
		const form = event.currentTarget as HTMLFormElement;
		const file = fileInput.files?.[0];

		if (!file) {
			importError = 'Selecciona un fichero CSV o Excel para importar';
			return;
		}

		isImporting = true;
		importError = '';
		importSummary = null;

		try {
			const formData = new FormData();
			formData.append('file', file);

			const response = await fetch('?/import', { method: 'POST', body: formData });
			const result: ActionResult = deserialize(await response.text());

			if (result.type === 'success' && result.data) {
				importSummary = result.data.summary as ImportSummary;
				form.reset();
				await invalidateAll();
			} else if (result.type === 'failure' && result.data) {
				importError = (result.data.error as string) || 'Error al importar el fichero';
			} else {
				importError = 'Error al importar el fichero';
			}
		} catch (err) {
			importError = 'Error al importar el fichero';
			console.error(err);
		} finally {
			isImporting = false;
		}
	}
</script>

<div class="mx-auto flex w-full max-w-7xl flex-col gap-6">
	<section class="kakebo-surface rounded-2xl p-6">
		<h1 class="text-2xl font-semibold text-[var(--kb-accent-strong)]">Importar y exportar datos</h1>
		<p class="kakebo-muted mt-2 text-sm">
			Sube un extracto bancario para registrar tus gastos e ingresos, o descarga una copia completa de tus datos.
		</p>
	</section>

	<section class="kakebo-surface rounded-xl p-6">
		<h2 class="text-lg font-semibold">Importar movimientos</h2>
		<p class="kakebo-muted mt-1 text-sm">
			Sube un fichero CSV o Excel (.xlsx) con columnas de fecha, concepto e importe. Los importes negativos se
			registran como gastos y los positivos como ingresos.
		</p>

		<form class="mt-4 flex flex-col gap-3 sm:flex-row sm:items-center" on:submit={handleImportSubmit}>
			<input
				bind:this={fileInput}
				type="file"
				name="file"
				accept=".csv,.xlsx"
				class="kakebo-panel w-full rounded-lg px-3 py-2 text-sm sm:max-w-sm"
				disabled={isImporting}
			/>
			<button class="kakebo-button" type="submit" disabled={isImporting}>
				{isImporting ? 'Importando…' : 'Importar fichero'}
			</button>
		</form>

		{#if importError}
			<div
				class="mt-4 flex items-center gap-2 rounded-xl border border-[#d08d6d] bg-[#f8e8df] px-4 py-3 text-sm text-[#73422b]"
			>
				<span>{importError}</span>
			</div>
		{/if}

		{#if importSummary}
			<div class="kakebo-panel mt-4 rounded-lg p-4 text-sm">
				{#if importSummary.importedCount === 0 && importSummary.skippedDuplicateCount === 0 && importSummary.errors.length === 0}
					<p>El fichero no tenía movimientos que importar.</p>
				{:else}
					<p>
						<strong>{importSummary.importedCount}</strong> movimientos importados ·
						<strong>{importSummary.skippedDuplicateCount}</strong> omitidos por estar duplicados
						{#if importSummary.errors.length > 0}
							· <strong>{importSummary.errors.length}</strong> filas con error
						{/if}
					</p>
					{#if importSummary.errors.length > 0}
						<ul class="mt-3 space-y-1 text-[#73422b]">
							{#each importSummary.errors as rowError (rowError.rowNumber)}
								<li>Fila {rowError.rowNumber}: {rowError.reason}</li>
							{/each}
						</ul>
					{/if}
				{/if}
			</div>
		{/if}
	</section>

	<section class="kakebo-surface rounded-xl p-6">
		<h2 class="text-lg font-semibold">Exportar datos</h2>
		<p class="kakebo-muted mt-1 text-sm">
			Descarga un fichero CSV con todos tus gastos e ingresos registrados.
		</p>
		<a class="kakebo-button mt-4 inline-block" href="/datos/export" download>Exportar datos</a>
	</section>
</div>
