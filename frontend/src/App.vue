<script setup>
import SearchPage from './components/SearchPage.vue'
</script>

<template>
  <div class="app">
    <header class="app-header">
      <div class="header-inner">
        <h1>R&amp;D 사업 검색 시스템</h1>
      </div>
    </header>
    <main class="app-main">
      <SearchPage />
    </main>
  </div>
</template>

<style scoped>
.app {
  min-height: 100vh;
  background: #f5f7fb;
  color: #222;
  font-family: system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
}

.app-header {
  padding: 12px 24px;
  background: #1f2933;
  color: white;
  box-shadow: 0 2px 4px rgba(15, 23, 42, 0.4);
}

.header-inner {
  max-width: 1200px;
  margin: 0 auto;
}

.app-header h1 {
  margin: 0;
  font-size: 18px;
}

.app-main {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}
</style>
