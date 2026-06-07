<script lang="ts">
  import type { CustomLink } from '$lib/api.js';
  export type { CustomLink };

  let { links = $bindable<CustomLink[]>([]) }: { links?: CustomLink[] } = $props();

  function add() {
    if (links.length < 5) links = [...links, { label: '', url: '' }];
  }

  function remove(i: number) {
    links = links.filter((_, j) => j !== i);
  }

  function updateField(i: number, key: keyof CustomLink, value: string) {
    links = links.map((l, j) => j === i ? { ...l, [key]: value } : l);
  }
</script>

<div class="link-editor">
  {#each links as link, i}
    <div class="link-row">
      <input
        type="text"
        class="link-input label-input"
        placeholder="Label"
        value={link.label}
        maxlength="60"
        oninput={(e) => updateField(i, 'label', (e.target as HTMLInputElement).value)}
      />
      <input
        type="url"
        class="link-input url-input"
        placeholder="https://..."
        value={link.url}
        oninput={(e) => updateField(i, 'url', (e.target as HTMLInputElement).value)}
      />
      <button type="button" class="btn-remove" onclick={() => remove(i)} aria-label="Remove link">×</button>
    </div>
  {/each}

  {#if links.length < 5}
    <button type="button" class="btn-add" onclick={add}>
      + Add link {#if links.length > 0}<span class="count">({links.length}/5)</span>{/if}
    </button>
  {:else}
    <p class="max-note">Maximum 5 links reached</p>
  {/if}
</div>

<style>
  .link-editor {
    display: flex;
    flex-direction: column;
    gap: 0.45rem;
  }

  .link-row {
    display: grid;
    grid-template-columns: 1fr 1.8fr auto;
    gap: 0.4rem;
    align-items: center;
  }

  .link-input {
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 7px;
    padding: 0.42rem 0.65rem;
    font-size: 0.82rem;
    font-family: inherit;
    color: #eeeef8;
    background: rgba(255, 255, 255, 0.055);
    outline: none;
    transition: border-color 0.15s, box-shadow 0.15s;
    color-scheme: dark;
    min-width: 0;
  }

  .link-input:focus {
    border-color: #818cf8;
    box-shadow: 0 0 0 3px rgba(129, 140, 248, 0.18);
  }

  .btn-remove {
    width: 26px;
    height: 26px;
    background: transparent;
    border: 1px solid rgba(248, 113, 113, 0.25);
    border-radius: 6px;
    color: #f87171;
    font-size: 1rem;
    line-height: 1;
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    transition: background 0.15s, border-color 0.15s;
  }

  .btn-remove:hover {
    background: rgba(248, 113, 113, 0.1);
    border-color: rgba(248, 113, 113, 0.5);
  }

  .btn-add {
    align-self: flex-start;
    background: transparent;
    border: 1px dashed rgba(255, 255, 255, 0.18);
    border-radius: 7px;
    color: rgba(200, 200, 225, 0.55);
    font-size: 0.8rem;
    font-family: inherit;
    padding: 0.38rem 0.75rem;
    cursor: pointer;
    transition: border-color 0.15s, color 0.15s;
  }

  .btn-add:hover {
    border-color: rgba(129, 140, 248, 0.4);
    color: #a5b4fc;
  }

  .count {
    opacity: 0.6;
  }

  .max-note {
    font-size: 0.75rem;
    color: rgba(200, 200, 225, 0.35);
    margin: 0;
  }
</style>
