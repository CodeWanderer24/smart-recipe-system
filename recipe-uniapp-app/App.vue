<script>
	export default {
		onLaunch: function() {
			console.log('App Launch')
		},
		onShow: function() {
			console.log('App Show')
		},
		onHide: function() {
			console.log('App Hide')
		},
		onError: function(err) {
			console.error('【全局异常捕获】App 发生崩溃: ', err);
			// 可以在这里将报错信息发给后端日志接口
		},
		onUnhandledRejection: function(err) {
			console.error('【全局 Promise 异常】', err);
		}
	}
</script>

<style lang="scss">
	/* 每个页面公共css */
	/* uview-plus 全局样式（必须在这里引入） */
	@import 'uview-plus/index.scss';

	/* 全局 CSS 变量 - 亮色/暗色主题支持 */
	page {
		--color-primary: #FF6B35;
		--color-primary-light: #ff8c4b;
		--color-success: #19be6b;
		--color-warning: #f39c12;
		--color-danger: #e74c3c;
		--color-info: #3498db;

		--bg-page: #f8f9fa;
		--bg-card: #ffffff;
		--bg-navbar: #FF6B35;
		--text-primary: #333333;
		--text-secondary: #666666;
		--text-placeholder: #999999;
		--text-disabled: #cccccc;
		--border-color: #f0f0f0;

		--shadow-card: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
		--shadow-navbar: 0 4rpx 12rpx rgba(255, 107, 53, 0.25);
		--radius-card: 20rpx;
		--radius-btn: 40rpx;
	}

	/* 暗色模式变量（可按需启用） */
	@media (prefers-color-scheme: dark) {
		page {
			--bg-page: #1a1a2e;
			--bg-card: #16213e;
			--bg-navbar: #16213e;
			--text-primary: #ffffff;
			--text-secondary: rgba(255, 255, 255, 0.8);
			--text-placeholder: rgba(255, 255, 255, 0.5);
			--border-color: rgba(255, 255, 255, 0.1);
			--shadow-card: 0 4rpx 16rpx rgba(0, 0, 0, 0.3);
		}
	}

	/* 强制暗色模式（可由用户在设置中开启） */
	page.dark-mode {
		--bg-page: #1a1a2e;
		--bg-card: #16213e;
		--bg-navbar: #16213e;
		--text-primary: #ffffff;
		--text-secondary: rgba(255, 255, 255, 0.8);
		--text-placeholder: rgba(255, 255, 255, 0.5);
		--border-color: rgba(255, 255, 255, 0.1);
		--shadow-card: 0 4rpx 16rpx rgba(0, 0, 0, 0.3);
	}
</style>
