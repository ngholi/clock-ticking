<script lang="ts">
  import type { SocialLinks } from '$lib/api.js';
  export type { SocialLinks };

  let { social = $bindable<SocialLinks>({}) }: { social?: SocialLinks } = $props();

  function update(key: keyof SocialLinks, value: string) {
    social = { ...social, [key]: value || undefined };
  }
</script>

<div class="social-editor">
  {#each [
    { key: 'twitter',   label: 'X / Twitter',  placeholder: 'https://x.com/username' },
    { key: 'instagram', label: 'Instagram',     placeholder: 'https://instagram.com/username' },
    { key: 'facebook',  label: 'Facebook',      placeholder: 'https://facebook.com/page' },
    { key: 'youtube',   label: 'YouTube',       placeholder: 'https://youtube.com/@channel' },
    { key: 'tiktok',    label: 'TikTok',        placeholder: 'https://tiktok.com/@username' },
  ] as platform}
    <div class="social-row">
      <span class="platform-label">{platform.label}</span>
      <input
        type="url"
        class="social-input"
        placeholder={platform.placeholder}
        value={social[platform.key as keyof SocialLinks] ?? ''}
        oninput={(e) => update(platform.key as keyof SocialLinks, (e.target as HTMLInputElement).value)}
      />
    </div>
  {/each}
</div>

<style>
  .social-editor {
    display: flex;
    flex-direction: column;
    gap: 0.45rem;
  }

  .social-row {
    display: grid;
    grid-template-columns: 90px 1fr;
    gap: 0.5rem;
    align-items: center;
  }

  .platform-label {
    font-size: 0.78rem;
    color: rgba(200, 200, 225, 0.5);
    white-space: nowrap;
  }

  .social-input {
    border: 1px solid rgba(255, 255, 255, 0.1);
    border-radius: 7px;
    padding: 0.42rem 0.65rem;
    font-size: 0.82rem;
    font-family: inherit;
    color: #eeeef8;
    background: rgba(255, 255, 255, 0.055);
    outline: none;
    width: 100%;
    box-sizing: border-box;
    transition: border-color 0.15s, box-shadow 0.15s;
    color-scheme: dark;
  }

  .social-input:focus {
    border-color: #818cf8;
    box-shadow: 0 0 0 3px rgba(129, 140, 248, 0.18);
  }
</style>
