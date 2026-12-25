-- ============================================================
-- 全局中文注释补全 - 第2批: SAi AI/RAG/Agent/Model 模块
-- 规则:
--   1. 主键 id 不改
--   2. 空注释 → 补中文
--   3. 外键字段加括号标注关联表
--   4. 技术术语(MCP/RAG/Token/API/JSON/UUID)保留英文
-- ============================================================

-- ========== sai_agent 智能体表 ==========
ALTER TABLE sai_agent
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '智能体ID',
  MODIFY COLUMN chat_model_id bigint(20) DEFAULT NULL COMMENT '关联对话模型ID(sai_model_config.id)',
  MODIFY COLUMN creator_id bigint(20) DEFAULT NULL COMMENT '创建者用户ID(sai_user.id)',
  MODIFY COLUMN app_id varchar(128) DEFAULT NULL COMMENT '关联应用ID(sai_app.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_agent_conversation 智能体对话表 ==========
ALTER TABLE sai_agent_conversation
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '对话ID',
  MODIFY COLUMN agent_id bigint(20) NOT NULL COMMENT '智能体ID(sai_agent.id)',
  MODIFY COLUMN user_id bigint(20) NOT NULL COMMENT '用户ID(sai_user.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_agent_conversation_record 对话记录表 ==========
ALTER TABLE sai_agent_conversation_record
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  MODIFY COLUMN agent_id bigint(20) NOT NULL COMMENT '智能体ID(sai_agent.id)',
  MODIFY COLUMN conversation_id varchar(64) NOT NULL COMMENT '对话ID(sai_agent_conversation.conversation_id)',
  MODIFY COLUMN user_id bigint(20) NOT NULL COMMENT '用户ID(sai_user.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- ========== sai_agent_mcp_server 智能体MCP服务绑定表 ==========
ALTER TABLE sai_agent_mcp_server
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
  MODIFY COLUMN agent_id bigint(20) NOT NULL COMMENT '智能体ID(sai_agent.id)',
  MODIFY COLUMN mcp_server_id bigint(20) NOT NULL COMMENT 'MCP服务ID(sai_mcp_server.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- ========== sai_agent_skill 智能体Skill绑定表 ==========
ALTER TABLE sai_agent_skill
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '绑定ID',
  MODIFY COLUMN agent_id bigint(20) NOT NULL COMMENT '智能体ID(sai_agent.id)',
  MODIFY COLUMN skill_id bigint(20) NOT NULL COMMENT 'Skill ID(sai_skill.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- ========== sai_agent_usage_stat 智能体使用统计表 ==========
ALTER TABLE sai_agent_usage_stat
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '统计ID',
  MODIFY COLUMN agent_id bigint(20) NOT NULL COMMENT '智能体ID(sai_agent.id)',
  MODIFY COLUMN user_id bigint(20) NOT NULL COMMENT '用户ID(sai_user.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_app 应用表 ==========
ALTER TABLE sai_app
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '应用ID',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_client_node 客户端节点表 ==========
ALTER TABLE sai_client_node
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '节点ID',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_mcp_server MCP服务表 ==========
ALTER TABLE sai_mcp_server
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'MCP服务ID',
  MODIFY COLUMN creator_id bigint(20) DEFAULT NULL COMMENT '创建者用户ID(sai_user.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_model_config 模型配置表 ==========
ALTER TABLE sai_model_config
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '模型配置ID',
  MODIFY COLUMN provider_id bigint(20) NOT NULL COMMENT '提供商ID(sai_model_provider.id)',
  MODIFY COLUMN owner_id bigint(20) DEFAULT NULL COMMENT '所有者用户ID(sai_user.id,NULL=全局)',
  MODIFY COLUMN created_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_model_provider 模型提供商表 ==========
ALTER TABLE sai_model_provider
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '提供商ID',
  MODIFY COLUMN created_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_model_usage_stat 模型使用统计表 ==========
ALTER TABLE sai_model_usage_stat
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '统计ID',
  MODIFY COLUMN model_id bigint(20) NOT NULL COMMENT '模型ID(sai_model_config.id)',
  MODIFY COLUMN user_id bigint(20) NOT NULL COMMENT '用户ID(sai_user.id)',
  MODIFY COLUMN created_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN updated_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_openapi_user OpenAPI用户表 ==========
ALTER TABLE sai_openapi_user
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'OpenAPI用户ID',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_resource 资源表 ==========
ALTER TABLE sai_resource
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '资源ID',
  MODIFY COLUMN creator_id bigint(20) DEFAULT NULL COMMENT '上传者ID(sai_user.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_skill Skill表 ==========
ALTER TABLE sai_skill
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'Skill ID',
  MODIFY COLUMN creator_id bigint(20) DEFAULT NULL COMMENT '创建者用户ID(sai_user.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_skill_file Skill文件表 ==========
ALTER TABLE sai_skill_file
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  MODIFY COLUMN skill_id bigint(20) NOT NULL COMMENT 'Skill ID(sai_skill.id)';

-- ========== sai_store_instance 存储/搜索引擎实例表 ==========
ALTER TABLE sai_store_instance
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '实例ID',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_user_agent 用户-智能体关联表 ==========
ALTER TABLE sai_user_agent
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  MODIFY COLUMN user_id bigint(20) NOT NULL COMMENT '用户ID(sai_user.id)',
  MODIFY COLUMN agent_id bigint(20) NOT NULL COMMENT '智能体ID(sai_agent.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间';

-- ========== sai_user (补之前没覆盖的) ==========
ALTER TABLE sai_user
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'SAi用户ID',
  MODIFY COLUMN resource_id bigint(20) DEFAULT NULL COMMENT '头像资源ID(sai_resource.id)',
  MODIFY COLUMN create_dt datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_rag (补 create_dt/update_dt) ==========
ALTER TABLE sai_rag
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'RAG知识库ID',
  MODIFY COLUMN embedding_model_id bigint(128) NOT NULL COMMENT '向量嵌入模型ID(sai_model_config.id)',
  MODIFY COLUMN rerank_model_id bigint(128) DEFAULT NULL COMMENT '重排序模型ID(sai_model_config.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_rag_chunk ==========
ALTER TABLE sai_rag_chunk
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '分片ID',
  MODIFY COLUMN rag_id bigint(20) NOT NULL COMMENT '知识库ID(sai_rag.id)',
  MODIFY COLUMN document_id bigint(20) NOT NULL COMMENT '文档ID(sai_rag_document.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_rag_document ==========
ALTER TABLE sai_rag_document
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '文档ID',
  MODIFY COLUMN rag_id bigint(20) NOT NULL COMMENT '知识库ID(sai_rag.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';

-- ========== sai_rag_document_image ==========
ALTER TABLE sai_rag_document_image
  MODIFY COLUMN id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '图片ID',
  MODIFY COLUMN rag_id bigint(20) NOT NULL COMMENT '知识库ID(sai_rag.id)',
  MODIFY COLUMN document_id bigint(20) NOT NULL COMMENT '文档ID(sai_rag_document.id)',
  MODIFY COLUMN chunk_id bigint(20) DEFAULT NULL COMMENT '分片ID(sai_rag_chunk.id)',
  MODIFY COLUMN resource_id bigint(20) DEFAULT NULL COMMENT '资源ID(sai_resource.id)',
  MODIFY COLUMN create_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  MODIFY COLUMN update_dt timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间';
