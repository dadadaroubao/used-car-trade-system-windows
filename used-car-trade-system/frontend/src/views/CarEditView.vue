<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import { carApi, fileApi } from '@/api'
import { resolveAssetUrl } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const uploading = ref(false)
const submitting = ref(false)
const fileList = ref([])
const form = reactive({
  title: '',
  mileage: 0,
  price: 0,
  description: '',
  conditionInfo: '',
  contactPhone: '',
  imageUrls: [],
})

function getEditableImageUrls(detail) {
  if (detail.images?.length) return [...detail.images]
  return detail.coverImage ? [detail.coverImage] : []
}

function buildUploadFile(url, index) {
  return {
    uid: `existing-${index}`,
    name: `image-${index + 1}`,
    status: 'success',
    url: resolveAssetUrl(url),
    response: { url },
  }
}

function removeImage(file) {
  const rawUrl = file.response?.url
  const previewUrl = file.url
  form.imageUrls = form.imageUrls.filter((item) => item !== rawUrl && resolveAssetUrl(item) !== previewUrl)
}

async function loadDetail() {
  loading.value = true
  try {
    const detail = await carApi.detail(route.params.id)
    if (!detail.canEdit) {
      ElMessage.error('你不能编辑这条车源')
      router.push(`/cars/${route.params.id}`)
      return
    }

    const imageUrls = getEditableImageUrls(detail)
    Object.assign(form, {
      title: detail.title,
      mileage: detail.mileage,
      price: Number(detail.price),
      description: detail.description || '',
      conditionInfo: detail.conditionInfo || '',
      contactPhone: detail.contactPhone || detail.seller.phone || '',
      imageUrls,
    })
    fileList.value = imageUrls.map(buildUploadFile)
  } catch (error) {
    ElMessage.error(error.message)
    router.push('/mine/cars')
  } finally {
    loading.value = false
  }
}

async function customUpload(options) {
  uploading.value = true
  try {
    const data = await fileApi.upload(options.file)
    form.imageUrls.push(data.url)
    options.onSuccess?.({ url: data.url })
    ElMessage.success('图片上传成功')
  } catch (error) {
    options.onError?.(error)
    ElMessage.error(error.message)
  } finally {
    uploading.value = false
  }
}

async function submit() {
  submitting.value = true
  try {
    await carApi.update(route.params.id, form)
    ElMessage.success('车辆信息已更新')
    router.push(`/cars/${route.params.id}`)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}

onMounted(loadDetail)
</script>

<template>
  <SectionPanel>
    <div class="section-heading">
      <div>
        <span class="eyebrow">Seller Console</span>
        <h2>编辑车辆</h2>
      </div>
    </div>
    <el-form v-loading="loading" :model="form" label-position="top" class="publish-form">
      <el-form-item label="标题">
        <el-input v-model="form.title" />
      </el-form-item>
      <el-form-item label="里程">
        <el-input-number v-model="form.mileage" :min="0" :step="10000" controls-position="right" />
      </el-form-item>
      <el-form-item label="售价">
        <el-input-number v-model="form.price" :min="1" :step="1000" controls-position="right" />
      </el-form-item>
      <el-form-item label="联系方式">
        <el-input v-model="form.contactPhone" />
      </el-form-item>
      <el-form-item label="车辆描述" class="full-row">
        <el-input v-model="form.description" type="textarea" :rows="4" />
      </el-form-item>
      <el-form-item label="车况信息" class="full-row">
        <el-input v-model="form.conditionInfo" type="textarea" :rows="4" />
      </el-form-item>
      <el-form-item label="车辆图片" class="full-row">
        <el-upload
          v-model:file-list="fileList"
          action="#"
          list-type="picture-card"
          :auto-upload="true"
          :http-request="customUpload"
          :on-remove="removeImage"
        >
          上传
        </el-upload>
      </el-form-item>
      <div class="actions full-row">
        <el-button plain @click="$router.back()">取消</el-button>
        <el-button :loading="submitting || uploading" type="warning" @click="submit">保存修改</el-button>
      </div>
    </el-form>
  </SectionPanel>
</template>

<style scoped>
.publish-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.full-row {
  grid-column: 1 / -1;
}

.actions {
  display: flex;
  gap: 12px;
}

@media (max-width: 760px) {
  .publish-form {
    grid-template-columns: 1fr;
  }
}
</style>
