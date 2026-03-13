<script setup>
import { onMounted, reactive, ref, watch } from 'vue'

const projects = ref([])
const totalElements = ref(0)
const page = ref(0)
const size = ref(20)
const loading = ref(false)
const error = ref('')

const ministries = ref([])
const agencies = ref([])
const fields = ref([])
const programTypes = ref([])

const searchForm = reactive({
  keyword: '',
  year: '',
  ministryId: '',
  agencyId: '',
  fieldId: '',
  programTypeId: '',
})

const selectedProject = ref(null)

// Excel 다운로드용 체크된 행 ID 목록
const selectedIds = ref([])
const selectAllCheckbox = ref(null)

// 등록/수정 폼 상태
const isEditing = ref(false)
const editingId = ref(null)
const form = reactive({
  projectCode: '',
  projectName: '',
  subprojectName: '',
  year: new Date().getFullYear(),
  ministryId: '',
  agencyId: '',
  fieldId: '',
  programTypeId: '',
  keywords: '',
  summary: '',
  originalUrl: '',
})

const isCreateModalOpen = ref(false)
const isUploadModalOpen = ref(false)
const uploadFile = ref(null)

async function fetchJson(url, options = {}, expectJson = true) {
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  }
  const res = await fetch(url, { ...options, headers })
  if (!res.ok) throw new Error(`요청 실패 (${res.status})`)
  if (!expectJson) return null
  const contentType = res.headers.get('Content-Type') || ''
  if (!contentType.includes('application/json')) {
    return null
  }
  return res.json()
}

async function loadMeta() {
  try {
    const [m, p] = await Promise.all([
      fetchJson('/api/meta/ministries'),
      fetchJson('/api/meta/program-types'),
    ])
    ministries.value = m
    programTypes.value = p
  } catch (e) {
    console.error(e)
  }
}

async function loadProjects(resetPage = false) {
  loading.value = true
  error.value = ''
  if (resetPage) {
    page.value = 0
    selectedIds.value = []
  }

  const params = new URLSearchParams()
  if (searchForm.keyword) params.append('keyword', searchForm.keyword)
  if (searchForm.year) params.append('year', searchForm.year)
  if (searchForm.ministryId) params.append('ministryId', searchForm.ministryId)
  if (searchForm.agencyId) params.append('agencyId', searchForm.agencyId)
  if (searchForm.fieldId) params.append('fieldId', searchForm.fieldId)
  if (searchForm.programTypeId) params.append('programTypeId', searchForm.programTypeId)
  params.append('page', page.value)
  params.append('size', size.value)

  try {
    const data = await fetchJson(`/api/projects?${params.toString()}`)
    projects.value = data.content ?? []
    totalElements.value = data.totalElements ?? 0
  } catch (e) {
    console.error(e)
    error.value = '검색 중 오류가 발생했습니다.'
  } finally {
    loading.value = false
  }
}

async function viewDetail(id) {
  loading.value = true
  error.value = ''
  selectedProject.value = null
  try {
    const data = await fetchJson(`/api/projects/${id}`)
    selectedProject.value = data
    // 상세는 읽기 전용으로 먼저 보여주고, 수정 버튼을 눌렀을 때 편집 모드로 전환한다.
    isEditing.value = false
    editingId.value = data.id
  } catch (e) {
    console.error(e)
    error.value = '상세 조회 중 오류가 발생했습니다.'
  } finally {
    loading.value = false
  }
}

function clearFilters() {
  searchForm.keyword = ''
  searchForm.year = ''
  searchForm.ministryId = ''
  searchForm.agencyId = ''
  searchForm.fieldId = ''
  searchForm.programTypeId = ''
  loadProjects(true)
}

function toggleSelect(id) {
  const idx = selectedIds.value.indexOf(id)
  if (idx === -1) selectedIds.value = [...selectedIds.value, id]
  else selectedIds.value = selectedIds.value.filter((x) => x !== id)
}

function toggleSelectAll() {
  if (selectedIds.value.length === projects.value.length) {
    selectedIds.value = []
  } else {
    selectedIds.value = projects.value.map((p) => p.id)
  }
}

function isSelected(id) {
  return selectedIds.value.includes(id)
}

function exportExcel() {
  if (!selectedIds.value.length) {
    error.value = '다운로드할 항목을 선택해 주세요.'
    return
  }
  const params = new URLSearchParams()
  selectedIds.value.forEach((id) => params.append('ids', id))
  window.location.href = `/api/projects/export/excel?${params.toString()}`
}

function exportPdfList() {
  if (!selectedIds.value.length) {
    error.value = '다운로드할 항목을 선택해 주세요.'
    return
  }
  const params = new URLSearchParams()
  selectedIds.value.forEach((id) => params.append('ids', id))
  window.location.href = `/api/projects/export/pdf?${params.toString()}`
}

function openUploadModal() {
  uploadFile.value = null
  isUploadModalOpen.value = true
}

function onUploadFileChange(event) {
  const files = event.target.files
  uploadFile.value = files && files.length > 0 ? files[0] : null
}

async function submitUpload() {
  if (!uploadFile.value) {
    error.value = '업로드할 엑셀 파일을 선택해 주세요.'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const formData = new FormData()
    formData.append('file', uploadFile.value)

    const res = await fetch('/api/projects/manage/upload-excel', {
      method: 'POST',
      body: formData,
    })
    if (!res.ok) {
      throw new Error(`엑셀 업로드 실패 (${res.status})`)
    }
    const result = await res.json().catch(() => null)
    console.log('Upload result', result)
    isUploadModalOpen.value = false
    uploadFile.value = null
    await loadProjects(true)
  } catch (e) {
    console.error(e)
    error.value = e.message || '엑셀 업로드 중 오류가 발생했습니다.'
  } finally {
    loading.value = false
  }
}

function exportPdf(id) {
  window.location.href = `/api/projects/${id}/export/pdf`
}

function resetForm() {
  editingId.value = null
  isEditing.value = false
  Object.assign(form, {
    projectCode: '',
    projectName: '',
    subprojectName: '',
    year: new Date().getFullYear(),
    ministryId: '',
    agencyId: '',
    fieldId: '',
    programTypeId: '',
    keywords: '',
    summary: '',
    originalUrl: '',
  })
}

function startCreate() {
  selectedProject.value = null
  editingId.value = null
  resetForm()
  isCreateModalOpen.value = true
}

function startEditFromDetail() {
  if (!selectedProject.value) return
  const data = selectedProject.value
  editingId.value = data.id
  isEditing.value = true
  Object.assign(form, {
    projectCode: data.projectCode || '',
    projectName: data.projectName || '',
    subprojectName: data.subprojectName || '',
    year: data.year || new Date().getFullYear(),
    ministryId: data.ministryId || '',
    agencyId: data.agencyId || '',
    fieldId: data.fieldId || '',
    programTypeId: data.programTypeId || '',
    keywords: data.keywords || '',
    summary: data.summary || '',
    originalUrl: data.originalUrl || '',
  })
}

async function deleteCurrent() {
  if (!selectedProject.value) return
  if (!confirm('이 항목을 삭제(비활성화)하시겠습니까?')) return
  loading.value = true
  error.value = ''
  try {
    await fetch(`/api/projects/manage/${selectedProject.value.id}`, {
      method: 'DELETE',
      headers: { 'Content-Type': 'application/json' },
    })
    selectedProject.value = null
    resetForm()
    await loadProjects(true)
  } catch (e) {
    console.error(e)
    error.value = '삭제 중 오류가 발생했습니다.'
  } finally {
    loading.value = false
  }
}

async function submitForm() {
  if (!form.projectName || !form.year || !form.ministryId || !form.agencyId) {
    error.value = '사업명, 연도, 부처 ID, 전담기관 ID는 필수입니다.'
    return
  }
  loading.value = true
  error.value = ''
  const payload = {
    projectCode: form.projectCode || null,
    projectName: form.projectName,
    subprojectName: form.subprojectName || null,
    year: Number(form.year),
    ministryId: Number(form.ministryId),
    agencyId: Number(form.agencyId),
    fieldId: form.fieldId ? Number(form.fieldId) : null,
    programTypeId: form.programTypeId ? Number(form.programTypeId) : null,
    keywords: form.keywords || null,
    summary: form.summary || null,
    originalUrl: form.originalUrl || null,
  }
  try {
    if (editingId.value == null || !isEditing.value) {
      await fetchJson('/api/projects/manage', {
        method: 'POST',
        body: JSON.stringify(payload),
      }, false)
    } else {
      await fetchJson(`/api/projects/manage/${editingId.value}`, {
        method: 'PUT',
        body: JSON.stringify(payload),
      }, false)
    }
    resetForm()
    isEditing.value = false
    isCreateModalOpen.value = false
    await loadProjects(true)
  } catch (e) {
    console.error(e)
    error.value = e.message || '저장 중 오류가 발생했습니다.'
  } finally {
    loading.value = false
  }
}

function cancelEdit() {
  // 편집 모드 종료 후, 선택된 상세만 유지
  resetForm()
  isEditing.value = false
}

function formatYear(y) {
  return y ?? ''
}

function formatName(main, sub) {
  if (sub) return `${main} - ${sub}`
  return main ?? ''
}

const totalPages = () => Math.ceil(totalElements.value / size.value)

function prevPage() {
  if (page.value > 0) {
    page.value -= 1
    loadProjects()
  }
}

function nextPage() {
  if (page.value < totalPages() - 1) {
    page.value += 1
    loadProjects()
  }
}

watch(
  () => [selectedIds.value.length, projects.value.length],
  () => {
    const el = selectAllCheckbox.value
    if (!el) return
    const n = projects.value.length
    const s = selectedIds.value.length
    el.indeterminate = n > 0 && s > 0 && s < n
  }
)

onMounted(async () => {
  await loadMeta()
  await loadProjects(true)
})
</script>

<template>
  <section class="search-page">
    <div class="panel">
      <h2>R&amp;D 사업 검색</h2>
      <div class="filters">
        <div class="field">
          <label>키워드</label>
          <input
            v-model="searchForm.keyword"
            type="text"
            placeholder="사업명, 세부사업명, 요약, 키워드 검색"
            @keyup.enter="loadProjects(true)"
          />
        </div>
        <div class="field">
          <label>연도</label>
          <input
            v-model="searchForm.year"
            type="number"
            min="2000"
            max="2100"
            placeholder="예: 2024"
          />
        </div>
        <div class="field">
          <label>부처</label>
          <select v-model="searchForm.ministryId">
            <option value="">전체</option>
            <option v-for="m in ministries" :key="m.id" :value="m.id">
              {{ m.name }}
            </option>
          </select>
        </div>
        <div class="field">
          <label>사업유형</label>
          <select v-model="searchForm.programTypeId">
            <option value="">전체</option>
            <option v-for="p in programTypes" :key="p.id" :value="p.id">
              {{ p.name }}
            </option>
          </select>
        </div>
      </div>
      <div class="actions">
        <button type="button" class="btn primary" @click="loadProjects(true)" :disabled="loading">
          검색
        </button>
        <button type="button" class="btn ghost" @click="clearFilters" :disabled="loading">
          초기화
        </button>
        <button
          type="button"
          class="btn outline"
          @click="exportExcel"
          :disabled="loading || !selectedIds.length"
        >
          Excel 다운로드 (선택 {{ selectedIds.length }}건)
        </button>
        <button
          type="button"
          class="btn outline"
          @click="exportPdfList"
          :disabled="loading || !selectedIds.length"
        >
          PDF 다운로드 (선택 {{ selectedIds.length }}건)
        </button>
        <button type="button" class="btn" @click="startCreate" :disabled="loading">
          신규 등록
        </button>
        <button type="button" class="btn ghost" @click="openUploadModal" :disabled="loading">
          엑셀 업로드
        </button>
      </div>
      <p class="hint">
        현재 조건으로 {{ totalElements }}건이 조회되었습니다.
      </p>
    </div>

    <div class="layout">
        <div class="panel list-panel">
        <h3>검색 결과</h3>
        <div v-if="error" class="error">{{ error }}</div>
        <div v-if="loading" class="loading">조회 중...</div>
        <table v-if="!loading && projects.length" class="result-table">
          <thead>
            <tr>
              <th class="th-check">
                <input
                  ref="selectAllCheckbox"
                  type="checkbox"
                  :checked="projects.length && selectedIds.length === projects.length"
                  @change="toggleSelectAll"
                />
              </th>
              <th style="width: 80px">연도</th>
              <th style="width: 360px">사업 / 세부사업</th>
              <th style="width: 150px">부처</th>
              <th style="width: 150px">전담기관</th>
              <th style="width: 150px">분야</th>
              <th style="width: 120px">사업유형</th>
              <th style="width: 90px">상세</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in projects" :key="p.id">
              <td class="td-check">
                <input type="checkbox" :checked="isSelected(p.id)" @change="toggleSelect(p.id)" />
              </td>
              <td>{{ formatYear(p.year) }}</td>
              <td>
                <div class="title-main">{{ p.projectName }}</div>
                <div v-if="p.subprojectName" class="title-sub">{{ p.subprojectName }}</div>
              </td>
              <td>{{ p.ministryName }}</td>
              <td>{{ p.agencyName }}</td>
              <td>{{ p.fieldName }}</td>
              <td>{{ p.programTypeName }}</td>
              <td>
                <button type="button" class="btn small" @click="viewDetail(p.id)">보기</button>
              </td>
            </tr>
          </tbody>
        </table>
        <p v-if="!loading && !projects.length" class="empty">
          검색 결과가 없습니다. 검색 조건을 변경해 보세요.
        </p>

        <div v-if="totalPages() > 1" class="pagination">
          <button type="button" class="btn small" @click="prevPage" :disabled="page === 0 || loading">
            이전
          </button>
          <span class="page-info">
            {{ page + 1 }} / {{ totalPages() }}
          </span>
          <button
            type="button"
            class="btn small"
            @click="nextPage"
            :disabled="page >= totalPages() - 1 || loading"
          >
            다음
          </button>
        </div>
      </div>

      <div class="panel detail-panel">
        <h3>상세 정보 / 등록·수정</h3>
        <p v-if="!selectedProject && !isEditing" class="hint">
          좌측 목록에서 항목을 선택하거나, 아래 폼을 사용해 신규 등록을 할 수 있습니다.
        </p>

        <div v-if="selectedProject && !isEditing" class="detail">
          <h4>{{ formatName(selectedProject.projectName, selectedProject.subprojectName) }}</h4>
          <dl>
            <div>
              <dt>연도</dt>
              <dd>{{ selectedProject.year }}</dd>
            </div>
            <div>
              <dt>부처</dt>
              <dd>{{ selectedProject.ministryName }}</dd>
            </div>
            <div>
              <dt>전담기관</dt>
              <dd>{{ selectedProject.agencyName }}</dd>
            </div>
            <div>
              <dt>연구분야</dt>
              <dd>{{ selectedProject.fieldName }}</dd>
            </div>
            <div>
              <dt>사업유형</dt>
              <dd>{{ selectedProject.programTypeName }}</dd>
            </div>
            <div>
              <dt>키워드</dt>
              <dd>{{ selectedProject.keywords }}</dd>
            </div>
            <div>
              <dt>요약</dt>
              <dd class="summary">{{ selectedProject.summary }}</dd>
            </div>
            <div>
              <dt>원문 링크</dt>
              <dd>
                <a
                  v-if="selectedProject.originalUrl"
                  :href="selectedProject.originalUrl"
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  {{ selectedProject.originalUrl }}
                </a>
                <span v-else>-</span>
              </dd>
            </div>
          </dl>

          <div class="detail-actions">
            <button type="button" class="btn outline" @click="exportPdf(selectedProject.id)">
              상세 PDF 다운로드
            </button>
            <button type="button" class="btn ghost" @click="startEditFromDetail">
              수정
            </button>
            <button type="button" class="btn small danger" @click="deleteCurrent">
              삭제
            </button>
          </div>
        </div>

        <div class="form-panel" v-if="isEditing && editingId">
          <h4>프로젝트 수정</h4>
          <form class="form" @submit.prevent="submitForm">
            <div class="field">
              <label>사업코드</label>
              <input v-model="form.projectCode" type="text" />
            </div>
            <div class="field">
              <label>사업명 *</label>
              <input v-model="form.projectName" type="text" required />
            </div>
            <div class="field">
              <label>세부사업명</label>
              <input v-model="form.subprojectName" type="text" />
            </div>
            <div class="field">
              <label>연도 *</label>
              <input v-model="form.year" type="number" min="2000" max="2100" required />
            </div>
            <div class="field">
              <label>부처 ID *</label>
              <input
                v-model="form.ministryId"
                type="number"
                min="1"
                placeholder="예: 1 (ministry 테이블 ID)"
                required
              />
            </div>
            <div class="field">
              <label>전담기관 ID *</label>
              <input
                v-model="form.agencyId"
                type="number"
                min="1"
                placeholder="예: 1 (agency 테이블 ID)"
                required
              />
            </div>
            <div class="field">
              <label>분야 ID</label>
              <input
                v-model="form.fieldId"
                type="number"
                min="1"
                placeholder="선택 (field 테이블 ID)"
              />
            </div>
            <div class="field">
              <label>사업유형 ID</label>
              <input
                v-model="form.programTypeId"
                type="number"
                min="1"
                placeholder="선택 (program_type 테이블 ID)"
              />
            </div>
            <div class="field">
              <label>키워드</label>
              <input
                v-model="form.keywords"
                type="text"
                placeholder="예: AI, 자율주행, 센서"
              />
            </div>
            <div class="field">
              <label>요약</label>
              <textarea v-model="form.summary" rows="4" />
            </div>
            <div class="field">
              <label>원문 링크 URL</label>
              <input v-model="form.originalUrl" type="url" placeholder="https://..." />
            </div>

            <div class="form-actions">
              <button type="submit" class="btn primary" :disabled="loading">
                저장
              </button>
              <button type="button" class="btn ghost" @click="cancelEdit" :disabled="loading">
                취소
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>

    <!-- 신규 등록 모달 -->
    <div v-if="isCreateModalOpen" class="modal-backdrop">
      <div class="modal">
        <h3>신규 프로젝트 등록</h3>
        <form class="form" @submit.prevent="submitForm">
          <div class="field">
            <label>사업코드</label>
            <input v-model="form.projectCode" type="text" />
          </div>
          <div class="field">
            <label>사업명 *</label>
            <input v-model="form.projectName" type="text" required />
          </div>
          <div class="field">
            <label>세부사업명</label>
            <input v-model="form.subprojectName" type="text" />
          </div>
          <div class="field">
            <label>연도 *</label>
            <input v-model="form.year" type="number" min="2000" max="2100" required />
          </div>
          <div class="field">
            <label>부처 ID *</label>
            <input
              v-model="form.ministryId"
              type="number"
              min="1"
              placeholder="예: 1 (ministry 테이블 ID)"
              required
            />
          </div>
          <div class="field">
            <label>전담기관 ID *</label>
            <input
              v-model="form.agencyId"
              type="number"
              min="1"
              placeholder="예: 1 (agency 테이블 ID)"
              required
            />
          </div>
          <div class="field">
            <label>분야 ID</label>
            <input
              v-model="form.fieldId"
              type="number"
              min="1"
              placeholder="선택 (field 테이블 ID)"
            />
          </div>
          <div class="field">
            <label>사업유형 ID</label>
            <input
              v-model="form.programTypeId"
              type="number"
              min="1"
              placeholder="선택 (program_type 테이블 ID)"
            />
          </div>
          <div class="field">
            <label>키워드</label>
            <input
              v-model="form.keywords"
              type="text"
              placeholder="예: AI, 자율주행, 센서"
            />
          </div>
          <div class="field">
            <label>요약</label>
            <textarea v-model="form.summary" rows="4" />
          </div>
          <div class="field">
            <label>원문 링크 URL</label>
            <input v-model="form.originalUrl" type="url" placeholder="https://..." />
          </div>

          <div class="form-actions">
            <button type="submit" class="btn primary" :disabled="loading">
              등록
            </button>
            <button
              type="button"
              class="btn ghost"
              @click="isCreateModalOpen = false"
              :disabled="loading"
            >
              닫기
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- 엑셀 업로드 모달 -->
    <div v-if="isUploadModalOpen" class="modal-backdrop">
      <div class="modal">
        <h3>엑셀 업로드로 일괄 등록</h3>
        <p class="hint">
          사전에 제공된 엑셀 템플릿 형식으로 작성된 파일만 업로드해 주세요.
        </p>
        <form class="form" @submit.prevent="submitUpload">
          <div class="field">
            <label>엑셀 파일 선택 (.xlsx)</label>
            <input type="file" accept=".xlsx" @change="onUploadFileChange" />
          </div>
          <div class="form-actions">
            <button type="submit" class="btn primary" :disabled="loading">
              업로드
            </button>
            <button
              type="button"
              class="btn ghost"
              @click="isUploadModalOpen = false"
              :disabled="loading"
            >
              닫기
            </button>
          </div>
        </form>
      </div>
    </div>
  </section>
</template>

<style scoped>
.search-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel {
  background: white;
  border-radius: 8px;
  padding: 16px 20px;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.08);
}

.panel h2,
.panel h3 {
  margin: 0 0 12px;
}

.filters {
  display: grid;
  grid-template-columns: 2fr 1fr 1.5fr 1.5fr;
  gap: 12px 16px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

label {
  font-size: 12px;
  color: #4b5563;
}

input,
select {
  border-radius: 6px;
  border: 1px solid #d1d5db;
  padding: 6px 8px;
  font-size: 14px;
}

input:focus,
select:focus {
  outline: none;
  border-color: #2563eb;
  box-shadow: 0 0 0 1px rgba(37, 99, 235, 0.2);
}

.actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

.btn {
  border-radius: 6px;
  border: none;
  padding: 6px 12px;
  font-size: 14px;
  cursor: pointer;
}

.btn.primary {
  background: #2563eb;
  color: white;
}

.btn.ghost {
  background: transparent;
  border: 1px solid #d1d5db;
}

.btn.outline {
  background: transparent;
  border: 1px solid #2563eb;
  color: #2563eb;
}

.btn.small {
  padding: 4px 8px;
  font-size: 13px;
}

.btn:disabled {
  opacity: 0.6;
  cursor: default;
}

.hint {
  margin-top: 8px;
  font-size: 12px;
  color: #6b7280;
}

.layout {
  display: grid;
  grid-template-columns: 2fr 1.2fr;
  gap: 16px;
}

.result-table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 8px;
  font-size: 13px;
}

.result-table th,
.result-table td {
  border-bottom: 1px solid #e5e7eb;
  padding: 8px 6px;
  text-align: left;
  vertical-align: top;
}

.result-table th {
  background: #f9fafb;
  font-weight: 600;
  font-size: 12px;
  color: #4b5563;
}

.th-check,
.td-check {
  width: 40px;
  text-align: center;
  vertical-align: middle;
}

.th-check input,
.td-check input {
  cursor: pointer;
}

.title-main {
  font-weight: 600;
}

.title-sub {
  font-size: 12px;
  color: #6b7280;
}

.empty {
  margin-top: 8px;
  font-size: 13px;
  color: #6b7280;
}

.loading {
  margin-top: 8px;
  font-size: 13px;
}

.error {
  margin-top: 8px;
  font-size: 13px;
  color: #b91c1c;
}

.pagination {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-info {
  font-size: 13px;
}

.detail {
  font-size: 13px;
}

.detail h4 {
  margin: 0 0 8px;
  font-size: 15px;
}

dl {
  margin: 0;
}

dl > div {
  display: grid;
  grid-template-columns: 80px 1fr;
  gap: 4px 8px;
  padding: 4px 0;
  border-bottom: 1px solid #f3f4f6;
}

dt {
  font-weight: 600;
  color: #4b5563;
}

dd {
  margin: 0;
}

.summary {
  white-space: pre-wrap;
}

.detail-actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 50;
}

.modal {
  background: #ffffff;
  border-radius: 10px;
  padding: 20px 24px;
  width: 520px;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.35);
}

.modal h3 {
  margin: 0 0 12px;
}

@media (max-width: 960px) {
  .filters {
    grid-template-columns: 1fr 1fr;
  }

  .layout {
    grid-template-columns: 1fr;
  }
}
</style>

