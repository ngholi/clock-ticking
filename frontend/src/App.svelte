<script>
  import { onMount } from 'svelte';

  let countdowns = [];
  let title = '';
  let targetDateTime = '';
  let now = new Date();

  const API_URL = 'http://localhost:8080/api/countdowns';

  onMount(async () => {
    await fetchCountdowns();
    const interval = setInterval(() => {
      now = new Date();
    }, 1000);
    return () => clearInterval(interval);
  });

  async function fetchCountdowns() {
    try {
      const response = await fetch(API_URL);
      countdowns = await response.json();
    } catch (e) {
      console.error('Failed to fetch countdowns', e);
    }
  }

  async function addCountdown() {
    if (!title || !targetDateTime) return;
    try {
      const response = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title, targetDateTime })
      });
      if (response.ok) {
        title = '';
        targetDateTime = '';
        await fetchCountdowns();
      }
    } catch (e) {
      console.error('Failed to add countdown', e);
    }
  }

  async function deleteCountdown(id) {
    try {
      await fetch(API_URL + '/' + id, { method: 'DELETE' });
      await fetchCountdowns();
    } catch (e) {
      console.error('Failed to delete countdown', e);
    }
  }

  function getTimeRemaining(target) {
    const total = Date.parse(target) - Date.parse(now);
    if (total <= 0) return 'Time is up!';
    
    const seconds = Math.floor((total / 1000) % 60);
    const minutes = Math.floor((total / 1000 / 60) % 60);
    const hours = Math.floor((total / (1000 * 60 * 60)) % 24);
    const days = Math.floor(total / (1000 * 60 * 60 * 24));

    return `${days}d ${hours}h ${minutes}m ${seconds}s`;
  }
</script>

<main>
  <h1>Countdown App</h1>

  <div class="card">
    <input type="text" bind:value={title} placeholder="Title" />
    <input type="datetime-local" bind:value={targetDateTime} />
    <button on:click={addCountdown}>Add Countdown</button>
  </div>

  <div class="countdowns">
    {#each countdowns as c}
      <div class="countdown-item">
        <h3>{c.title}</h3>
        <p class="timer">{getTimeRemaining(c.targetDateTime)}</p>
        <p class="target">Target: {new Date(c.targetDateTime).toLocaleString()}</p>
        <button class="delete-btn" on:click={() => deleteCountdown(c.id)}>Delete</button>
      </div>
    {/each}
  </div>
</main>

<style>
  .countdowns {
    display: flex;
    flex-wrap: wrap;
    gap: 1rem;
    justify-content: center;
    margin-top: 2rem;
  }
  .countdown-item {
    border: 1px solid #444;
    border-radius: 8px;
    padding: 1rem;
    width: 250px;
    background: #333;
  }
  .timer {
    font-size: 1.5rem;
    font-weight: bold;
    color: #646cff;
  }
  .target {
    font-size: 0.8rem;
    color: #888;
  }
  .delete-btn {
    background-color: #ff4444;
    margin-top: 10px;
  }
  .delete-btn:hover {
    background-color: #cc0000;
  }
  input {
    padding: 0.5rem;
    margin-right: 0.5rem;
    border-radius: 4px;
    border: 1px solid #ccc;
  }
</style>
