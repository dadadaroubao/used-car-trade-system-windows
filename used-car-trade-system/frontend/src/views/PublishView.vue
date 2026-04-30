<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import SectionPanel from '@/components/SectionPanel.vue'
import { analyticsApi, carApi, fileApi } from '@/api'
import { formatPrice } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const uploading = ref(false)
const submitting = ref(false)
const prediction = ref(null)
const fileList = ref([])
const form = reactive({
  title: '',
  brand: '',
  model: '',
  regYear: 2020,
  mileage: 40000,
  price: 100000,
  gearbox: '自动',
  fuelType: '汽油',
  city: '上海',
  color: '白色',
  description: '',
  conditionInfo: '',
  contactPhone: authStore.user?.phone || '',
  imageUrls: [],
})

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

async function smartEstimate() {
  try {
    prediction.value = await analyticsApi.predictPrice({
      brand: form.brand,
      model: form.model,
      regYear: form.regYear,
      mileage: form.mileage,
      gearbox: form.gearbox,
      fuelType: form.fuelType,
    })
    if (!form.title && form.brand && form.model) {
      form.title = `${form.regYear} ${form.brand}${form.model} 优选车源`
    }
  } catch (error) {
    ElMessage.error(error.message)
  }
}

async function submit() {
  submitting.value = true
  try {
    await carApi.create(form)
    ElMessage.success('车辆已提交审核')
    Object.assign(form, {
      title: '',
      brand: '',
      model: '',
      regYear: 2020,
      mileage: 40000,
      price: 100000,
      gearbox: '自动',
      fuelType: '汽油',
      city: '上海',
      color: '白色',
      description: '',
      conditionInfo: '',
      contactPhone: authStore.user?.phone || '',
      imageUrls: [],
    })
    fileList.value = []
    prediction.value = null
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="publish-grid">
    <SectionPanel>
      <div class="section-heading">
        <div>
          <span class="eyebrow">Listing Studio</span>
          <h2>发布车辆</h2>
        </div>
      </div>
      <el-form :model="form" label-position="top" class="publish-form">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="例如：2021 特斯拉 Model 3 后驱版" />
        </el-form-item>
        <el-form-item label="品牌">
          <el-input v-model="form.brand" />
        </el-form-item>
        <el-form-item label="车型">
          <el-input v-model="form.model" />
        </el-form-item>
        <el-form-item label="上牌年份">
          <el-input-number v-model="form.regYear" :min="2005" :max="2026" controls-position="right" />
        </el-form-item>
        <el-form-item label="里程">
          <el-input-number v-model="form.mileage" :min="0" :step="10000" controls-position="right" />
        </el-form-item>
        <el-form-item label="售价">
          <el-input-number v-model="form.price" :min="1" :step="1000" controls-position="right" />
        </el-form-item>
        <el-form-item label="变速箱">
          <el-select v-model="form.gearbox">
            <el-option label="自动" value="自动" />
            <el-option label="手动" value="手动" />
          </el-select>
        </el-form-item>
        <el-form-item label="燃油类型">
          <el-select v-model="form.fuelType">
            <el-option label="汽油" value="汽油" />
            <el-option label="混动" value="混动" />
            <el-option label="纯电" value="纯电" />
          </el-select>
        </el-form-item>
        <el-form-item label="城市">
          <el-input v-model="form.city" />
        </el-form-item>
        <el-form-item label="颜色">
          <el-input v-model="form.color" />
        </el-form-item>
        <el-form-item label="联系方式">
          <el-input v-model="form.contactPhone" />
        </el-form-item>
        <el-form-item label="车辆描述" class="full-row">
          <el-input v-model="form.description" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="车况信息" class="full-row">
          <el-input
            v-model="form.conditionInfo"
            type="textarea"
            :rows="4"
            placeholder="例如：无重大事故、可复检、保养记录完整"
          />
        </el-form-item>
        <el-form-item label="车辆图片" class="full-row">
          <el-upload
            v-model:file-list="fileList"
            action="#"
            list-type="picture-card"
            :auto-upload="true"
            :http-request="customUpload"
            :on-remove="(file) => { const url = file.response?.url || file.url; form.imageUrls = form.imageUrls.filter(item => item !== url) }"
          >
            上传
          </el-upload>
          <p class="muted">图片会保存到后端本地目录，数据库只记录访问路径。</p>
        </el-form-item>
        <div class="actions full-row">
          <el-button :loading="uploading" plain @click="smartEstimate">先做智能估价</el-button>
          <el-button :loading="submitting" type="warning" @click="submit">提交审核</el-button>
        </div>
      </el-form>
    </SectionPanel>

    <SectionPanel>
      <div class="section-heading">
        <div>
          <span class="eyebrow">Assistive Pricing</span>
          <h2>智能估价面板</h2>
        </div>
      </div>
      <div v-if="prediction" class="estimate-box">
        <span class="chip">Spark 参考结果</span>
        <strong>{{ formatPrice(prediction.predictedPrice) }}</strong>
        <p class="muted">{{ prediction.basis }}</p>
        <div class="metric-grid single">
          <div class="metric-card">
            <span class="eyebrow">Confidence</span>
            <strong>{{ Number(prediction.confidence).toFixed(2) }}</strong>
          </div>
          <div class="metric-card">
            <span class="eyebrow">Peer Count</span>
            <strong>{{ prediction.peers }}</strong>
          </div>
        </div>
      </div>
      <div v-else class="empty-box">
        先填写品牌、车型、年份和里程，再点击“先做智能估价”。
      </div>
    </SectionPanel>
  </div>
</template>

<style scoped>
.publish-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(320px, 0.7fr);
  gap: 24px;
}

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

.estimate-box strong {
  display: block;
  margin: 18px 0 12px;
  font-family: 'Bebas Neue', sans-serif;
  font-size: 64px;
}

.single {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  margin-top: 22px;
}

@media (max-width: 1024px) {
  .publish-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .publish-form {
    grid-template-columns: 1fr;
  }
}
</style>
