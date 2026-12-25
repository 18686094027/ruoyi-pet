<template>
  <div class="cashier">
    <div class="cashier-left">
      <el-card class="search-card" shadow="never">
        <div class="member-search">
          <div style="display:flex;gap:8px;margin-bottom:10px">
            <el-input v-model="searchKeyword" placeholder="搜索会员姓名/手机号" clearable style="flex:1" @keyup.enter="handleSearchMember">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" @click="handleSearchMember">搜索</el-button>
            <el-button @click="showMemberDialog = true">新增会员</el-button>
          </div>
          <div v-if="selectedMember" class="member-info">
            <el-avatar :size="48" :style="{ background: itemColor(selectedMember) }">
              {{ memberDisplayName(selectedMember)?.charAt(0)?.toUpperCase() || 'U' }}
            </el-avatar>
            <div class="member-detail">
              <div class="member-name">{{ memberDisplayName(selectedMember) }} <el-tag size="small" type="success" style="margin-left:6px">{{ levelText(selectedMember.levelId) }}</el-tag></div>
              <div class="member-meta">手机号 {{ selectedMember.phone || '-' }} · 余额 ¥{{ formatMoney(selectedMember.balance) }} · 积分 {{ selectedMember.points || 0 }}</div>
            </div>
            <el-button type="warning" size="small" @click="openRechargeDialog"><el-icon><Wallet /></el-icon> 充值</el-button>
            <el-button link type="danger" @click="selectedMember = null; searchKeyword = ''"><el-icon><Close /></el-icon></el-button>
          </div>
          <div v-else class="member-info empty-tip">
            <el-icon :size="36" color="#bbb"><User /></el-icon>
            <span>未选择会员，默认为散客</span>
          </div>
        </div>
      </el-card>

      <el-card class="product-card" shadow="never">
        <template #header>
          <div class="card-header">
            <el-tabs v-model="activeTab" @tab-change="handleTabChange">
              <el-tab-pane label="商品" name="product" />
              <el-tab-pane label="服务" name="service" />
              <el-tab-pane label="活体" name="live" />
            </el-tabs>
            <el-input v-model="productSearch" :placeholder="'搜索' + tabLabel" clearable style="width:220px" @keyup.enter="loadProducts">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
          </div>
        </template>
        <div v-if="productLoading" style="text-align:center;color:#999;padding:40px 0">加载中...</div>
        <div v-else-if="productList.length === 0" style="text-align:center;color:#999;padding:40px 0">暂无{{ tabLabel }}</div>
        <div v-else class="product-grid">
          <div v-for="item in productList" :key="activeTab + '-' + item.id" class="product-item" @click="addToCart(item)">
            <div class="product-img" :style="{ background: itemColor(item) }">
              <el-icon :size="36" color="#fff"><Goods /></el-icon>
            </div>
            <div class="product-info">
              <div class="product-name">{{ item.productName || item.name }}</div>
              <div class="product-price">¥{{ formatMoney(item.price || item.salePrice) }}</div>
              <div class="product-stock">库存: {{ item.stock || '--' }}</div>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <el-card class="cart-card" shadow="never">
      <template #header>
        <div class="cart-header">
          <span><el-icon><ShoppingCart /></el-icon> 购物车 ({{ totalQuantity }})</span>
          <el-button v-if="cart.length > 0" link type="danger" @click="clearCart"><el-icon><Close /></el-icon> 清空</el-button>
        </div>
      </template>
      <div v-if="cart.length === 0" class="empty-cart">
        <el-icon :size="48" color="#ddd"><ShoppingCart /></el-icon>
        <p>购物车空空如也，快去添加商品吧</p>
        <el-button style="margin-top:12px" @click="showHangDrawer = true">
          <el-icon><VideoPause /></el-icon> 查看挂单
        </el-button>
      </div>
      <div v-else class="cart-items">
        <div v-for="(item, index) in cart" :key="item.id + '-' + index" class="cart-item">
          <div class="item-info">
            <div class="item-name">{{ item.name }}</div>
            <div class="item-price">¥{{ formatMoney(item.price) }} × {{ item.quantity }}</div>
          </div>
          <el-input-number v-model="item.quantity" :min="1" :max="item.type === ITEM_TYPE.LIVE ? 1 : 999" size="small" class="item-quantity" controls-position="right" />
          <div class="item-subtotal">¥{{ formatMoney(item.price * item.quantity) }}</div>
          <el-icon class="remove-btn" :size="18" @click="removeFromCart(index)"><Close /></el-icon>
        </div>
      </div>
      <div v-if="cart.length > 0" class="cart-total">
        <div class="total-row"><span>商品数量</span><span>{{ totalQuantity }} 件</span></div>
        <div class="total-row"><span>合计金额</span><span class="total-amount">¥{{ formatMoney(totalAmount) }}</span></div>
      </div>
      <div v-if="cart.length > 0" class="cart-actions">
        <el-button class="action-btn" size="large" @click="handleHang">
          <el-icon><VideoPause /></el-icon> 挂单
        </el-button>
        <el-button class="action-btn" size="large" type="success" @click="openPayDialog">
          <el-icon><Money /></el-icon> 结算
        </el-button>
      </div>
      <div v-if="cart.length > 0" style="text-align:center;margin-top:8px">
        <el-button link @click="showHangDrawer = true"><el-icon><Wallet /></el-icon> 查看挂单</el-button>
      </div>
    </el-card>

    <el-dialog v-model="showPayDialog" title="确认支付" width="520px">
      <div class="pay-dialog">
        <div class="pay-summary">
          <div class="summary-row">
            <span>应收金额</span>
            <span class="money">¥{{ formatMoney(totalAmount) }}</span>
          </div>
          <div class="summary-row">
            <span>商品数量</span>
            <span>{{ totalQuantity }} 件</span>
          </div>
          <div class="summary-row">
            <span>客单会员</span>
            <span>{{ selectedMember ? memberDisplayName(selectedMember) : '散客' }}</span>
          </div>
        </div>

        <el-divider content-position="left">支付方式</el-divider>
        <div class="pay-methods">
          <div class="method-item" :class="{ active: payMethod === PAY_TYPE.CASH }" @click="selectPayMethod(PAY_TYPE.CASH)">
            <el-icon :size="28"><Money /></el-icon><span>现金</span>
          </div>
          <div class="method-item" :class="{ active: payMethod === PAY_TYPE.WECHAT }" @click="selectPayMethod(PAY_TYPE.WECHAT)">
            <el-icon :size="28"><Wallet /></el-icon><span>微信</span>
          </div>
          <div class="method-item" :class="{ active: payMethod === PAY_TYPE.ALIPAY }" @click="selectPayMethod(PAY_TYPE.ALIPAY)">
            <el-icon :size="28"><ChatDotRound /></el-icon><span>支付宝</span>
          </div>
          <div class="method-item" :class="{ active: payMethod === PAY_TYPE.MEMBER_CARD }" @click="selectPayMethod(PAY_TYPE.MEMBER_CARD)">
            <el-icon :size="28"><CreditCard /></el-icon><span>会员卡</span>
          </div>
          <div class="method-item" :class="{ active: payMethod === PAY_TYPE.QR_CODE }" @click="selectPayMethod(PAY_TYPE.QR_CODE)">
            <el-icon :size="28"><Iphone /></el-icon><span>收款码</span>
          </div>
        </div>

        <template v-if="payMethod === PAY_TYPE.QR_CODE">
          <el-divider content-position="left">扫码收款</el-divider>
          <div class="qr-pay">
            <div v-if="qrCodeList.length > 0" class="qr-display">
              <el-image :src="baseApi + currentQrCode.qrCodeUrl" fit="contain" style="width: 200px; height: 200px; border: 1px solid #eee; border-radius: 8px" />
              <div class="qr-tip" v-if="currentQrCode.qrName">{{ currentQrCode.qrName }}</div>
              <div class="qr-tip">请顾客扫描上方收款码完成支付</div>
              <div v-if="qrCodeList.length > 1" class="qr-switch">
                <el-button size="small" :disabled="qrIndex === 0" @click="switchQr(-1)">上一个</el-button>
                <span class="qr-index">{{ qrIndex + 1 }} / {{ qrCodeList.length }}</span>
                <el-button size="small" :disabled="qrIndex >= qrCodeList.length - 1" @click="switchQr(1)">下一个</el-button>
              </div>
              <el-button type="primary" plain size="small" @click="loadQrCode" :loading="qrLoading">刷新收款码</el-button>
            </div>
            <el-empty v-else description="当前店铺未配置收款码" :image-size="80">
              <template #description>
                <p>当前店铺未配置收款码</p>
                <p style="font-size:12px;color:#999">请在「店铺收款配置」中上传收款码图片</p>
              </template>
            </el-empty>
          </div>
        </template>

        <template v-if="payMethod === PAY_TYPE.CASH">
          <el-divider content-position="left">现金收款</el-divider>
          <div class="cash-pay">
            <div class="cash-row">
              <span class="cash-label">实收金额</span>
              <el-input-number
                v-model="cashReceived"
                :min="0"
                :precision="2"
                :step="10"
                controls-position="right"
                class="cash-input"
                @change="calcChange"
              />
              <span class="cash-unit">元</span>
            </div>
            <div class="cash-quick">
              <span>快捷:</span>
              <el-button size="small" @click="setCashQuick(totalAmount.value)">正好</el-button>
              <el-button size="small" @click="setCashQuick(50)">50</el-button>
              <el-button size="small" @click="setCashQuick(100)">100</el-button>
              <el-button size="small" @click="setCashQuick(200)">200</el-button>
              <el-button size="small" @click="setCashQuick(500)">500</el-button>
            </div>
            <div class="cash-result">
              <div class="result-row">
                <span>应收</span>
                <span class="val">¥{{ formatMoney(totalAmount) }}</span>
              </div>
              <div class="result-row">
                <span>实收</span>
                <span class="val">¥{{ formatMoney(cashReceived) }}</span>
              </div>
              <div class="result-row change" :class="{ deficit: changeAmount < 0 }">
                <span>{{ changeAmount >= 0 ? '找零' : '不足' }}</span>
                <span class="val big">¥{{ formatMoney(Math.abs(changeAmount)) }}</span>
              </div>
            </div>
          </div>
        </template>

        <template v-if="payMethod === PAY_TYPE.MEMBER_CARD">
          <el-divider content-position="left">会员卡支付</el-divider>
          <div class="cash-pay">
            <div class="member-pick">
              <el-select
                v-model="payMemberKeyword"
                filterable
                remote
                clearable
                placeholder="输入会员姓名/手机号搜索"
                :remote-method="remoteSearchMember"
                :loading="payMemberLoading"
                style="width:100%"
                @change="onPayMemberPick"
              >
                <el-option
                  v-for="m in payMemberOptions"
                  :key="m.id"
                  :label="memberDisplayName(m) + ' (' + (m.phone || '-') + ')'"
                  :value="m"
                >
                  <span>{{ memberDisplayName(m) }}</span>
                  <span style="float:right;color:#999;font-size:12px">余额 ¥{{ formatMoney(m.balance) }}</span>
                </el-option>
              </el-select>
            </div>
            <div v-if="!selectedMember" style="text-align:center;padding:16px;color:#f56c6c;font-size:14px">
              <el-icon :size="18" style="vertical-align:-3px;margin-right:4px"><Warning /></el-icon>请先搜索并选择会员
            </div>
            <div v-else class="cash-result">
              <div class="result-row">
                <span>会员</span>
                <span class="val">{{ memberDisplayName(selectedMember) }} <span style="color:#999;font-size:12px">({{ selectedMember.phone || '-' }})</span></span>
              </div>
              <div class="result-row">
                <span>卡内原余额</span>
                <span class="val">¥{{ formatMoney(selectedMember.balance) }}</span>
              </div>
              <div class="result-row">
                <span>本次扣除</span>
                <span class="val big" style="color:#f56c6c">-¥{{ formatMoney(totalAmount) }}</span>
              </div>
              <div class="result-row change" :class="{ deficit: (selectedMember.balance || 0) < totalAmount }">
                <span>支付后余额</span>
                <span class="val big">¥{{ formatMoney((selectedMember.balance || 0) - totalAmount) }}</span>
              </div>
            </div>
          </div>
        </template>
      </div>
      <template #footer>
        <el-button @click="showPayDialog = false">取消</el-button>
        <template v-if="payMethod === PAY_TYPE.CASH">
          <el-button type="primary" :loading="paying" :disabled="changeAmount < 0" @click="handlePay">
            {{ changeAmount >= 0 ? '收款确认结算' : '金额不足' }}
          </el-button>
        </template>
        <template v-else-if="payMethod === PAY_TYPE.MEMBER_CARD">
          <el-button type="primary" :loading="paying" :disabled="!selectedMember || (selectedMember.balance || 0) < totalAmount" @click="handlePay">
            {{ !selectedMember ? '请选择会员' : ((selectedMember.balance || 0) < totalAmount ? '余额不足' : '确认会员卡支付') }}
          </el-button>
        </template>
        <template v-else-if="payMethod === PAY_TYPE.QR_CODE">
          <el-button type="primary" :loading="paying" :disabled="qrCodeList.length === 0" @click="handlePay">
            {{ qrCodeList.length === 0 ? "未配置收款码" : "确认已收款" }}
          </el-button>
        </template>
        <template v-else>
          <el-button type="primary" :loading="paying" @click="handlePay">确认支付</el-button>
        </template>
      </template>
    </el-dialog>

    <el-dialog v-model="showRechargeDialog" title="会员充值" width="520px" :close-on-click-modal="false">
      <div class="recharge-info">
        <div class="member-row">
          <el-avatar :size="42" :style="{ background: itemColor(selectedMember) }">
            {{ memberDisplayName(selectedMember)?.charAt(0)?.toUpperCase() || 'U' }}
          </el-avatar>
          <div>
            <div style="font-weight:600">{{ memberDisplayName(selectedMember) }}</div>
            <div style="color:#999;font-size:12px">原余额 ¥{{ formatMoney(selectedMember?.balance) }}</div>
          </div>
        </div>
      </div>

      <el-divider content-position="left">充值金额</el-divider>
      <div class="recharge-amount">
        <div class="quick-row">
          <el-button
            v-for="q in [50, 100, 200, 300, 500, 1000]"
            :key="q"
            :type="rechargeAmount === q ? 'primary' : 'default'"
            @click="rechargeAmount = q"
          >¥{{ q }}</el-button>
        </div>
        <el-input-number v-model="rechargeAmount" :min="1" :precision="2" :step="10" style="width:100%" />
      </div>

      <el-divider content-position="left">赠送金额 <span style="color:#999;font-size:12px">(选填，如充100送20)</span></el-divider>
      <el-input-number v-model="rechargeGift" :min="0" :precision="2" :step="10" style="width:100%" />

      <el-divider content-position="left">支付方式</el-divider>
      <el-radio-group v-model="rechargePayType">
        <el-radio :value="PAY_TYPE.WECHAT">微信</el-radio>
        <el-radio :value="PAY_TYPE.ALIPAY">支付宝</el-radio>
        <el-radio :value="PAY_TYPE.CASH">现金</el-radio>
        <el-radio :value="PAY_TYPE.OTHER">银行卡</el-radio>
      </el-radio-group>

      <div class="recharge-summary">
        <div class="summary-row"><span>顾客应付</span><span class="big">¥{{ formatMoney(rechargeAmount) }}</span></div>
        <div class="summary-row"><span>赠送金额</span><span style="color:#e6a23c">+¥{{ formatMoney(rechargeGift) }}</span></div>
        <div class="summary-row total"><span>到账余额</span><span class="big" style="color:#67c23a">¥{{ formatMoney(rechargeAmount + rechargeGift) }}</span></div>
        <div class="summary-row"><span>充值后余额</span><span>¥{{ formatMoney((selectedMember?.balance || 0) + rechargeAmount + rechargeGift) }}</span></div>
      </div>

      <template #footer>
        <el-button @click="showRechargeDialog = false">取消</el-button>
        <el-button type="primary" :loading="recharging" @click="confirmRecharge">确认充值</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="showHangDrawer" title="挂单列表" size="420px">
      <template #header>
        <span style="font-size:16px;font-weight:600"><el-icon><VideoPause /></el-icon> 挂单 ({{ hangList.length }})</span>
        <el-button link type="primary" @click="loadHangList" style="margin-left:auto">刷新</el-button>
      </template>
      <div v-if="hangLoading" style="text-align:center;color:#999;padding:40px 0">加载中...</div>
      <div v-else-if="hangList.length === 0" style="text-align:center;color:#999;padding:60px 0">
        <el-icon :size="40" color="#ddd"><VideoPause /></el-icon>
        <p style="margin-top:12px">暂无挂单</p>
      </div>
      <div v-else class="hang-list">
        <div v-for="h in hangList" :key="h.id" class="hang-item">
          <div class="hang-top">
            <el-tag size="small" type="info">{{ h.orderNo }}</el-tag>
            <span class="hang-time">{{ formatTime(h.createdAt) }}</span>
          </div>
          <div class="hang-member">
            <el-icon><User /></el-icon>
            <span>{{ h.memberName || '散客' }}</span>
            <span v-if="h.memberPhone" class="hang-phone">{{ h.memberPhone }}</span>
          </div>
          <div class="hang-summary">
            <span>{{ h.itemCount }} 件商品</span>
            <span class="hang-amount">¥{{ formatMoney(h.totalAmount) }}</span>
          </div>
          <div class="hang-actions">
            <el-button type="primary" size="small" @click="pickHang(h)">解挂继续</el-button>
            <el-button size="small" @click="payHang(h)">解挂并支付</el-button>
            <el-button size="small" type="danger" plain @click="confirmDeleteHang(h)">删除</el-button>
          </div>
        </div>
      </div>
    </el-drawer>

    <el-dialog v-model="showMemberDialog" title="新增会员" width="480px">
      <el-form :model="newMember" label-width="80px">
        <el-form-item label="姓名" required>
          <el-input v-model="newMember.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号" required>
          <el-input v-model="newMember.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="newMember.gender">
            <el-radio :label="1">男</el-radio>
            <el-radio :label="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="生日">
          <el-date-picker v-model="newMember.birthday" type="date" placeholder="选择生日" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showMemberDialog = false">取消</el-button>
        <el-button type="primary" :loading="creatingMember" @click="confirmAddMember">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, User, Close, ShoppingCart, VideoPause, Money,
  Wallet, ChatDotRound, Warning, CreditCard, Goods, Iphone
} from '@element-plus/icons-vue'
import { searchMember, getCashierProductList, getCashierLiveList, hangList as getHangList, saveHang, deleteHang, checkout, getQrCode } from '@/api/biz/cashier'
import { createMember, doRechargeMember, getMemberByPhone, shareMemberToStore } from '@/api/biz/member'
import { getProductByBarcode } from '@/api/biz/product'
import { useScanner } from '@/composables/useScanner'
import { formatMoney } from '@/utils/format'

interface CartItem { id: number; name: string; price: number; quantity: number; type: number }

const PAY_TYPE = { WECHAT: 1, ALIPAY: 2, CASH: 3, MEMBER_CARD: 4, OTHER: 5, QR_CODE: 6 } as const
const ITEM_TYPE = { PRODUCT: 1, SERVICE: 2, LIVE: 5 } as const
const ORDER_TYPE = { CHECKOUT: 1, RECHARGE: 2, CARD: 3, LIVE: 4 } as const

const searchKeyword = ref('')
const productSearch = ref('')
const activeTab = ref('product')
const selectedMember = ref<any>(null)
const payMemberKeyword = ref<any>('')
const payMemberLoading = ref(false)
const payMemberOptions = ref<any[]>([])

async function remoteSearchMember(q: string) {
  if (!q || q.length < 1) { payMemberOptions.value = []; return }
  payMemberLoading.value = true
  try {
    const res: any = await searchMember(q, 1, 10)
    payMemberOptions.value = res.data?.list || []
  } catch { payMemberOptions.value = [] }
  finally { payMemberLoading.value = false }
}

function onPayMemberPick(val: any) {
  if (val && val.id) {
    selectedMember.value = val
  }
}
const showPayDialog = ref(false)
const showMemberDialog = ref(false)
const showHangDrawer = ref(false)
const payMethod = ref(PAY_TYPE.WECHAT)
const paying = ref(false)
const showRechargeDialog = ref(false)
const baseApi = import.meta.env.VITE_APP_BASE_API
const qrCodeList = ref<any[]>([])
const qrIndex = ref(0)
const qrLoading = ref(false)
const recharging = ref(false)
const rechargeAmount = ref(100)
const rechargeGift = ref(0)
const rechargePayType = ref(PAY_TYPE.WECHAT)
const creatingMember = ref(false)
const hangLoading = ref(false)
const hangList = ref<any[]>([])
const activeHangId = ref<number | null>(null)
const cashReceived = ref(0)

const productLoading = ref(false)
const productList = ref<any[]>([])
const cart = ref<CartItem[]>([])
const newMember = reactive({ name: '', phone: '', gender: 2, birthday: null })

const colorPool = ['#1890ff', '#52c41a', '#faad14', '#722ed1', '#eb2f96', '#13c2c2', '#fa541c', '#2f54eb']
function itemColor(item: any) { return colorPool[(item.id || 0) % colorPool.length] }
function levelText(levelId: number) { return (levelId || 1) >= 2 ? 'VIP' : '普通' }
function memberDisplayName(m: any) { return m?.realName || m?.nickname || m?.name || '-' }
function formatTime(t: string) {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n: number) => n.toString().padStart(2, '0')
  return (d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
}

async function handleSearchMember() {
  const keyword = searchKeyword.value.trim()
  if (!keyword) { selectedMember.value = null; return }
  try {
    const res: any = await searchMember(keyword, 1, 5)
    const list: any[] = res.data?.list || []
    if (list.length > 0) {
      selectedMember.value = list[0]
      ElMessage.success('已选择会员: ' + memberDisplayName(list[0]))
    } else {
      ElMessage.warning('未找到该会员')
    }
  } catch { ElMessage.warning('搜索会员失败') }
}

function handleTabChange() { productSearch.value = ''; loadProducts() }

const tabLabel = computed(() => activeTab.value === 'product' ? '商品' : activeTab.value === 'service' ? '服务' : '活体')

function currentItemType() {
  return activeTab.value === 'product' ? ITEM_TYPE.PRODUCT : activeTab.value === 'service' ? ITEM_TYPE.SERVICE : ITEM_TYPE.LIVE
}

async function loadProducts() {
  productLoading.value = true
  try {
    if (activeTab.value === 'live') {
      const res: any = await getCashierLiveList(productSearch.value || undefined)
      const list: any[] = res.data || []
      productList.value = list.map((p: any) => ({
        id: p.id,
        productName: (p.petName || '') + (p.petNo ? ' ' + p.petNo : ''),
        price: Number(p.salePrice || 0),
        stock: '在库',
        petNo: p.petNo,
        breed: p.breed
      }))
    } else {
      const type = activeTab.value === 'product' ? ITEM_TYPE.PRODUCT : ITEM_TYPE.SERVICE
      const res: any = await getCashierProductList(productSearch.value || undefined, type, 1, 100)
      productList.value = res.data?.list || []
    }
  } catch { productList.value = [] } finally { productLoading.value = false }
}

function addToCart(item: any) {
  const price = item.price || item.salePrice || 0
  const name = item.productName || item.name || ''
  const type = currentItemType()
  const existing = cart.value.find(c => c.id === item.id && c.type === type)
  if (existing) {
    if (type === ITEM_TYPE.LIVE) { ElMessage.warning('活体为唯一商品，不可增加数量'); return }
    existing.quantity++
  } else {
    cart.value.push({ id: item.id, name, price, quantity: 1, type })
  }
}
function removeFromCart(index: number) { cart.value.splice(index, 1) }
function clearCart() { cart.value = []; activeHangId.value = null }

async function loadHangList() {
  hangLoading.value = true
  try {
    const res: any = await getHangList()
    hangList.value = res.data || []
  } catch { hangList.value = [] } finally { hangLoading.value = false }
}

async function handleHang() {
  if (cart.value.length === 0) { ElMessage.warning('购物车为空，无法挂单'); return }
  try {
    await saveHang({
      memberId: selectedMember.value?.id || null,
      orderType: orderType.value,
      totalAmount: totalAmount.value,
      items: cart.value.map(i => ({ id: i.id, name: i.name, price: i.price, quantity: i.quantity, type: i.type }))
    })
    ElMessage.success('挂单成功')
    cart.value = []
    selectedMember.value = null
    activeHangId.value = null
    await loadHangList()
  } catch { ElMessage.error('挂单失败') }
}

async function handleScan(code: string) {
  try {
    const res: any = await getProductByBarcode(code)
    const p = res.data
    if (!p) { ElMessage.warning('未找到条码: ' + code); return }
    const idx = cart.value.findIndex((c: any) => c.id === p.id)
    if (idx >= 0) cart.value[idx].quantity += 1
    else cart.value.push({ id: p.id, name: p.productName, price: Number(p.salePrice || p.price || 0), quantity: 1, type: ITEM_TYPE.PRODUCT })
    ElMessage.success('已添加: ' + p.productName)
  } catch { ElMessage.error('扫码查询失败') }
}
useScanner(handleScan)

function pickHang(h: any) {
  if (h.memberId) selectedMember.value = { id: h.memberId, nickname: h.memberName, phone: h.memberPhone }
  else selectedMember.value = null
  cart.value = (h.items || []).map((it: any) => ({
    id: it.productId || it.serviceId,
    name: it.itemName,
    price: Number(it.price),
    quantity: it.quantity,
    type: it.itemType
  }))
  activeHangId.value = h.id
  showHangDrawer.value = false
  ElMessage.success('已解挂: ' + h.id)
}

async function payHang(h: any) {
  pickHang(h)
  showHangDrawer.value = false
  payMethod.value = PAY_TYPE.CASH
  openPayDialog()
  activeHangId.value = h.id
}

async function confirmDeleteHang(h: any) {
  try {
    await ElMessageBox.confirm('确认删除挂单 ' + h.id + ' ? 该操作不可恢复', '删除挂单', { type: 'warning' })
    await deleteHang(h.id)
    ElMessage.success('已删除')
    await loadHangList()
  } catch {}
}

function openRechargeDialog() {
  if (!selectedMember.value) { ElMessage.warning('请先选择会员'); return }
  rechargeAmount.value = 100
  rechargeGift.value = 0
  rechargePayType.value = PAY_TYPE.WECHAT
  showRechargeDialog.value = true
}

async function confirmRecharge() {
  if (!selectedMember.value) return
  if (rechargeAmount.value <= 0) { ElMessage.warning('充值金额必须大于0'); return }
  recharging.value = true
  try {
    const res: any = await doRechargeMember(selectedMember.value.id, {
      rechargeAmount: rechargeAmount.value,
      giftAmount: rechargeGift.value,
      source: 1,
      payType: rechargePayType.value,
      remark: '收银台充值'
    })
    const orderNo = res.data?.orderNo
    ElMessage.success(`充值成功！单号 ${orderNo}，到账余额 ¥${formatMoney(rechargeAmount.value + rechargeGift.value)}`)
    showRechargeDialog.value = false
    selectedMember.value.balance = (selectedMember.value.balance || 0) + rechargeAmount.value + rechargeGift.value
    selectedMember.value.totalRecharge = (selectedMember.value.totalRecharge || 0) + rechargeAmount.value
    selectedMember.value.totalGift = (selectedMember.value.totalGift || 0) + rechargeGift.value
  } catch (e: any) {
    ElMessage.error(e?.message || '充值失败')
  } finally {
    recharging.value = false
  }
}

async function handlePay() {
  if (cart.value.length === 0) { ElMessage.warning('购物车为空'); return }
  if (payMethod.value === PAY_TYPE.CASH && changeAmount.value < 0) {
    ElMessage.warning('实收金额不足应收金额'); return
  }
  paying.value = true
  try {
    const payAmount = payMethod.value === PAY_TYPE.CASH ? cashReceived.value : totalAmount.value
    const change = payMethod.value === PAY_TYPE.CASH ? Math.max(0, changeAmount.value) : 0

    const orderNo = await checkout({
      hangId: activeHangId.value,
      memberId: selectedMember.value?.id || null,
      orderType: orderType.value,
      totalAmount: totalAmount.value,
      payAmount: payAmount,
      changeAmount: change,
      payType: payMethod.value,
      items: cart.value.map(i => ({ id: i.id, name: i.name, price: i.price, quantity: i.quantity, type: i.type }))
    })
    ElMessage.success(`支付成功！订单号: ${orderNo}` + (payMethod.value === PAY_TYPE.CASH && change > 0 ? ` 找零 ¥${formatMoney(change)}` : ''))
    showPayDialog.value = false
    cart.value = []
    selectedMember.value = null
    activeHangId.value = null
    await loadHangList()
    await loadProducts()
  } catch { ElMessage.error('支付失败，请重试') } finally { paying.value = false }
}

async function confirmAddMember() {
  if (!newMember.name || !newMember.phone) { ElMessage.warning('请填写完整信息'); return }
  creatingMember.value = true
  try {
    const phoneCheck: any = await getMemberByPhone(newMember.phone)
    if (phoneCheck.data?.exists && phoneCheck.data.visible) {
      ElMessage.warning('该手机号已是本店会员，请直接搜索使用')
      return
    } else if (phoneCheck.data?.exists && !phoneCheck.data.visible) {
      const existing = phoneCheck.data.member
      try {
        await ElMessageBox.confirm(
          '手机号 ' + newMember.phone + ' 已被会员 #' + existing.id + ' ' + (existing.nickname || existing.realName || '') + ' 注册（所属其他店铺）。是否将该会员共享到当前店铺？共享后余额和积分各店独立核算。',
          '会员已存在',
          { confirmButtonText: '共享到此店', cancelButtonText: '取消', type: 'info' }
        )
      } catch { return }
      await shareMemberToStore(existing.id)
      ElMessage.success('已共享到本店')
      showMemberDialog.value = false
      Object.assign(newMember, { name: '', phone: '', gender: 2, birthday: null })
      handleSearchMember()
      return
    }
    await createMember({ realName: newMember.name, phone: newMember.phone, gender: newMember.gender, birthday: newMember.birthday })
    ElMessage.success('会员创建成功')
    showMemberDialog.value = false
    Object.assign(newMember, { name: '', phone: '', gender: 2, birthday: null })
    handleSearchMember()
  } finally { creatingMember.value = false }
}

const totalQuantity = computed(() => cart.value.reduce((s, i) => s + i.quantity, 0))
const totalAmount = computed(() => cart.value.reduce((s, i) => s + i.price * i.quantity, 0))
const orderType = computed(() => cart.value.some(i => i.type === ITEM_TYPE.LIVE) ? ORDER_TYPE.LIVE : ORDER_TYPE.CHECKOUT)
const payMethodText = computed(() => ({ 1: '微信', 2: '支付宝', 3: '现金', 4: '会员卡', 5: '其他', 6: '收款码' } as any)[payMethod.value] || '')

const changeAmount = computed(() => Number((cashReceived.value - totalAmount.value).toFixed(2)))

function selectPayMethod(method: number) {
  payMethod.value = method
  if (method === PAY_TYPE.CASH) {
    cashReceived.value = Number(formatMoney(totalAmount.value))
  }
  if (method === PAY_TYPE.MEMBER_CARD) {
    if (selectedMember.value) {
      payMemberKeyword.value = selectedMember.value
      payMemberOptions.value = [selectedMember.value]
    } else {
      payMemberKeyword.value = ''
      payMemberOptions.value = []
    }
  }
  if (method === PAY_TYPE.QR_CODE) {
    loadQrCode()
  }
}

async function loadQrCode() {
  qrLoading.value = true
  try {
    const res: any = await getQrCode()
    qrCodeList.value = res.data?.list || []
    qrIndex.value = 0
    if (qrCodeList.value.length === 0) {
      ElMessage.warning('当前店铺未配置收款码，请先在店铺收款配置中上传')
    }
  } catch { qrCodeList.value = [] } finally { qrLoading.value = false }
}

const currentQrCode = computed(() => qrCodeList.value[qrIndex.value] || {})

function switchQr(dir: number) {
  const next = qrIndex.value + dir
  if (next >= 0 && next < qrCodeList.value.length) {
    qrIndex.value = next
  }
}
function calcChange() {
  cashReceived.value = Number(formatMoney(cashReceived.value))
}

function setCashQuick(val: number) {
  cashReceived.value = Number(formatMoney(val))
}

function openPayDialog() {
  if (cart.value.length === 0) { ElMessage.warning('购物车为空'); return }
  cashReceived.value = Number(formatMoney(totalAmount.value))
  if (payMethod.value === PAY_TYPE.MEMBER_CARD) {
    if (selectedMember.value) {
      payMemberKeyword.value = selectedMember.value
      payMemberOptions.value = [selectedMember.value]
    } else {
      payMemberKeyword.value = ''
      payMemberOptions.value = []
    }
  }
  showPayDialog.value = true
}

const route = useRoute()

onMounted(async () => {
  loadProducts()
  loadHangList()
  const petId = route.query.petId
  if (petId) {
    try {
      const res: any = await getCashierLiveList()
      const list: any[] = res.data || []
      const pet = list.find((p: any) => String(p.id) === String(petId))
      if (pet) {
        activeTab.value = 'live'
        addToCart({
          id: pet.id,
          productName: (pet.petName || '') + (pet.petNo ? ' ' + pet.petNo : ''),
          price: Number(pet.salePrice || 0)
        })
        ElMessage.success('已加入购物车，请选择会员与支付方式结算')
      } else {
        ElMessage.warning('该活体不在库或不可售')
      }
    } catch { ElMessage.warning('加载活体信息失败') }
  }
})
</script>

<style lang="scss" scoped>
.recharge-info .member-row { display: flex; align-items: center; gap: 12px; }
.recharge-amount .quick-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 12px; }
.recharge-summary { margin-top: 16px; padding: 16px; background: #f7f8fa; border-radius: 8px;
  .summary-row { display: flex; justify-content: space-between; padding: 4px 0; color: #666;
    .big { font-size: 18px; font-weight: 700; color: #333; }
    &.total { border-top: 1px dashed #e0e0e0; padding-top: 12px; margin-top: 8px; }
  }
}
.cashier { display: flex; gap: 16px; height: calc(100vh - 120px);
  .cashier-left { flex: 1; display: flex; flex-direction: column; gap: 16px; overflow: hidden; }
  .cashier-right { width: 380px; flex-shrink: 0; }
  .search-card { flex-shrink: 0;
    .member-search { margin-bottom: 16px; }
    .member-info { display: flex; align-items: center; gap: 16px; padding: 12px; background: #f6ffed; border-radius: 8px; border: 1px solid #b7eb8f;
      .member-detail { flex: 1; .member-name { font-size: 16px; font-weight: 600; color: #333; margin-bottom: 4px; } .member-meta { font-size: 12px; color: #666; } }
      .empty-tip { display: flex; align-items: center; gap: 12px; color: #999; span { font-size: 14px; } }
    }
  }
  .product-card { flex: 1; overflow: hidden; display: flex; flex-direction: column;
    :deep(.el-card__body) { flex: 1; overflow-y: auto; }
    .card-header { display: flex; justify-content: space-between; align-items: center; width: 100%; }
    .product-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(140px, 1fr)); gap: 12px;
      .product-item { background: #fff; border: 1px solid #e8e8e8; border-radius: 8px; padding: 12px; cursor: pointer; transition: all 0.2s;
        &:hover { border-color: #1890ff; box-shadow: 0 2px 8px rgba(24,144,255,.15); transform: translateY(-2px); }
        .product-img { width: 100%; height: 80px; border-radius: 6px; display: flex; align-items: center; justify-content: center; margin-bottom: 8px; }
        .product-info { .product-name { font-size: 13px; color: #333; margin-bottom: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
          .product-price { font-size: 16px; font-weight: bold; color: #f56c6c; } .product-stock { font-size: 11px; color: #999; margin-top: 2px; } }
      }
    }
  }
  .cart-card { height: 100%; display: flex; flex-direction: column;
    :deep(.el-card__body) { flex: 1; display: flex; flex-direction: column; padding: 12px; overflow: hidden; }
    .cart-header { display: flex; justify-content: space-between; align-items: center; }
    .cart-items { flex: 1; overflow-y: auto;
      .cart-item { display: flex; align-items: center; padding: 10px 0; border-bottom: 1px solid #f0f0f0;
        .item-info { flex: 1; min-width: 0; .item-name { font-size: 13px; color: #333; margin-bottom: 2px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } .item-price { font-size: 12px; color: #999; } }
        .item-quantity { margin: 0 8px; }
        .item-subtotal { width: 70px; text-align: right; font-size: 14px; font-weight: 600; color: #f56c6c; }
        .remove-btn { margin-left: 8px; color: #ccc; cursor: pointer; &:hover { color: #f56c6c; } }
      }
    }
    .empty-cart { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #999; p { margin-top: 12px; font-size: 14px; } }
    .cart-total { padding: 12px 0; border-top: 2px solid #f0f0f0;
      .total-row { display: flex; justify-content: space-between; padding: 4px 0; font-size: 14px; color: #666;
        .total-amount { font-size: 22px; font-weight: bold; color: #f56c6c; }
      }
    }
    .cart-actions { display: flex; gap: 12px; .action-btn { flex: 1; height: 44px; font-size: 16px; } }
  }
  .pay-dialog {
    .pay-summary { padding: 0 4px;
      .summary-row { display: flex; justify-content: space-between; padding: 6px 0; font-size: 14px; color: #555;
        .money { font-size: 20px; font-weight: bold; color: #f56c6c; }
      }
    }
    .pay-methods { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px;
      .method-item { border: 2px solid #e8e8e8; border-radius: 8px; padding: 16px 8px; text-align: center; cursor: pointer; transition: all 0.2s; display: flex; flex-direction: column; align-items: center; gap: 8px;
        &:hover { border-color: #1890ff; } &.active { border-color: #1890ff; background: #e6f7ff; color: #1890ff; }
        span { font-size: 13px; }
      }
    }
    .cash-pay { padding: 0 4px;
      .member-pick { margin-bottom: 16px; }
      .cash-row { display: flex; align-items: center; gap: 12px; margin-bottom: 10px;
        .cash-label { font-size: 14px; color: #555; width: 80px; text-align: right; }
        .cash-input { flex: 1; }
        .cash-unit { font-size: 14px; color: #999; }
      }
      .cash-quick { display: flex; align-items: center; gap: 6px; margin-bottom: 16px; color: #666; font-size: 13px; }
      .cash-result { background: #fafafa; border-radius: 8px; padding: 14px 16px;
        .result-row { display: flex; justify-content: space-between; align-items: center; padding: 4px 0; font-size: 14px; color: #555;
          .val { font-weight: 500; color: #333; }
          &.change .val { color: #52c41a; }
          &.change.deficit .val { color: #f56c6c; }
          &.change .val.big { font-size: 20px; font-weight: bold; }
        }
      }
    }
  }
}
.hang-list { padding: 8px;
  .hang-item { background: #fafafa; border: 1px solid #eee; border-radius: 10px; padding: 14px; margin-bottom: 12px;
    .hang-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;
      .hang-time { font-size: 12px; color: #999; }
    }
    .hang-member { display: flex; align-items: center; gap: 6px; color: #333; font-weight: 500; margin-bottom: 6px;
      .hang-phone { font-size: 12px; color: #999; font-weight: normal; }
    }
    .hang-summary { display: flex; justify-content: space-between; align-items: center; color: #666; font-size: 13px; margin-bottom: 10px;
      .hang-amount { font-weight: bold; color: #f56c6c; font-size: 16px; }
    }
    .hang-actions { display: flex; gap: 8px; justify-content: flex-end; }
  }
}
.qr-pay {
  .qr-display { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 16px 0; }
  .qr-tip { font-size: 13px; color: #666; }
  .qr-switch { display: flex; align-items: center; gap: 8px; margin: 8px 0; }
  .qr-index { font-size: 13px; color: #666; min-width: 50px; text-align: center; }
}
</style>
